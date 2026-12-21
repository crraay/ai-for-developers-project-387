package com.callcalendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.callcalendar.api.BlackoutRequest;
import com.callcalendar.api.BlackoutResponse;
import com.callcalendar.api.BookingResponse;
import com.callcalendar.api.CreateBookingRequest;
import com.callcalendar.api.HostBookingResponse;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.core.type.GenericArgument;
import io.micronaut.http.HttpMethod;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Host blackout CRUD against real Postgres: persistence, host-timezone rendering, DST handling,
 * strict validation, active-booking overlap rejection, and isolation from guest availability.
 */
@MicronautTest
class BlackoutFlowTest {

  private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
  private static final String PATH = "/api/host/blackouts";
  private static final long QUICK_CHAT_ID = 1L;
  private static final DateTimeFormatter LOCAL = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm");

  @Inject
  @Client("/")
  HttpClient client;

  @Inject DataSource dataSource;

  @BeforeEach
  void clearBlackoutsAndRestoreSettings() throws Exception {
    clearWrites();
  }

  @AfterEach
  void cleanupAfterTest() throws Exception {
    clearWrites();
  }

  private void clearWrites() throws Exception {
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      statement.executeUpdate("DELETE FROM blackout");
      statement.executeUpdate("DELETE FROM booking");
      statement.executeUpdate(
          "INSERT INTO host_settings (id, timezone) VALUES (1, 'Europe/Berlin')"
              + " ON CONFLICT (id) DO UPDATE SET timezone = EXCLUDED.timezone");
    }
  }

  @Test
  void migrationCreatesBlackoutTableWithoutSeedRows() throws Exception {
    assertEquals(List.of("id", "start_at", "end_at"), blackoutColumns());
    assertEquals(0, blackoutCount());

    SQLException ex =
        assertThrows(
            SQLException.class,
            () -> {
              try (Connection connection = dataSource.getConnection();
                  Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                    "INSERT INTO blackout (start_at, end_at) VALUES ("
                        + "TIMESTAMPTZ '2026-01-01 10:00:00+00',"
                        + " TIMESTAMPTZ '2026-01-01 10:00:00+00')");
              }
            });
    assertEquals("23514", ex.getSQLState());
    assertEquals(0, blackoutCount());
  }

  @Test
  void listIsEmptyThenOrderedByUtcStartAndId() {
    assertTrue(list().isEmpty());

    BlackoutResponse later = create("2026-07-01T12:00", "2026-07-01T13:00");
    BlackoutResponse first = create("2026-07-01T10:00", "2026-07-01T11:00");
    BlackoutResponse secondSameStart = create("2026-07-01T10:00", "2026-07-01T11:30");

    assertEquals(
        List.of(first.id(), secondSameStart.id(), later.id()),
        list().stream().map(BlackoutResponse::id).toList());
  }

  @Test
  void createPersistsHostLocalBoundsAsUtcInstants() throws Exception {
    BlackoutResponse summer = create("2026-07-01T10:00", "2026-07-01T11:00");
    assertEquals("2026-07-01T10:00", summer.start());
    assertEquals("2026-07-01T11:00", summer.end());
    assertEquals(Instant.parse("2026-07-01T08:00:00Z"), dbInstant(summer.id(), "start_at"));
    assertEquals(Instant.parse("2026-07-01T09:00:00Z"), dbInstant(summer.id(), "end_at"));

    BlackoutResponse winter = create("2026-01-15T10:00", "2026-01-15T11:00");
    assertEquals(Instant.parse("2026-01-15T09:00:00Z"), dbInstant(winter.id(), "start_at"));
    assertEquals(Instant.parse("2026-01-15T10:00:00Z"), dbInstant(winter.id(), "end_at"));

    assertTrue(list().stream().anyMatch(row -> row.id() == summer.id()));
    assertTrue(list().stream().anyMatch(row -> row.id() == winter.id()));
  }

  @Test
  void updateReplacesBoundsAndUnknownIdIs404() throws Exception {
    BlackoutResponse created = create("2026-07-01T10:00", "2026-07-01T11:00");

    BlackoutResponse updated = update(created.id(), "2026-07-02T12:00", "2026-07-02T14:00");
    assertEquals(created.id(), updated.id());
    assertEquals("2026-07-02T12:00", updated.start());
    assertEquals("2026-07-02T14:00", updated.end());
    assertEquals(Instant.parse("2026-07-02T10:00:00Z"), dbInstant(created.id(), "start_at"));

    assertProblem(
        404,
        HttpRequest.PUT(
            PATH + "/999999", new BlackoutRequest("2026-07-02T12:00", "2026-07-02T14:00")),
        "no blackout");

    String before = list().get(0).start();
    assertProblem(
        400,
        HttpRequest.PUT(PATH + "/" + created.id(), new BlackoutRequest("not-a-time", "x")),
        "start");
    assertEquals(before, list().get(0).start());
  }

  @Test
  void deleteRemovesTheBlackoutAndUnknownIdIs404() throws Exception {
    BlackoutResponse created = create("2026-07-01T10:00", "2026-07-01T11:00");

    HttpResponse<?> deleted =
        client.toBlocking().exchange(HttpRequest.DELETE(PATH + "/" + created.id()));
    assertEquals(204, deleted.code());
    assertTrue(deleted.getBody(String.class).isEmpty());
    assertEquals(0, blackoutCount());
    assertTrue(list().isEmpty());

    assertProblem(404, HttpRequest.DELETE(PATH + "/" + created.id()), "no blackout");
    assertProblem(404, HttpRequest.DELETE(PATH + "/999999"), "no blackout");
  }

  @Test
  void invalidInputsAre400ProblemJsonAndSaveNothing() throws Exception {
    assertRawProblem("{");
    assertRawProblem("");
    assertRawProblem("   ");
    assertRawProblem("null");
    assertRawProblem("[]");
    assertRawProblem("{}");
    assertRawProblem("{\"start\":null,\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00\",\"end\":null}");
    assertRawProblem("{\"start\":123,\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00\",\"end\":true}");
    assertRawProblem("{\"start\":\"09:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T9:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01 10:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00+02:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00Z\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"not-a-time\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-02-30T10:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-13-01T10:00\",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T25:00\",\"end\":\"2026-07-01T26:00\"}");
    assertRawProblem("{\"start\":\" \",\"end\":\"2026-07-01T11:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T10:00\",\"end\":\"2026-07-01T10:00\"}");
    assertRawProblem("{\"start\":\"2026-07-01T11:00\",\"end\":\"2026-07-01T10:00\"}");
    assertRawProblem("{\"start\":\"2026-03-29T02:30\",\"end\":\"2026-03-29T04:00\"}");
    assertEquals(0, blackoutCount());

    BlackoutResponse existing = create("2026-07-01T10:00", "2026-07-01T11:00");
    assertProblem(
        400,
        HttpRequest.PUT(PATH + "/" + existing.id(), new BlackoutRequest(null, "2026-07-01T11:00")),
        "start");
    assertEquals("2026-07-01T10:00", list().get(0).start());
  }

  @Test
  void fallBackAmbiguousTimeResolvesToEarlierOffset() throws Exception {
    BlackoutResponse created = create("2026-10-25T02:30", "2026-10-25T03:30");

    assertEquals("2026-10-25T02:30", created.start());
    assertEquals("2026-10-25T03:30", created.end());
    assertEquals(Instant.parse("2026-10-25T00:30:00Z"), dbInstant(created.id(), "start_at"));
    assertEquals(Instant.parse("2026-10-25T02:30:00Z"), dbInstant(created.id(), "end_at"));
  }

  @Test
  void hostTimezoneControlsInterpretationAndRendering() throws Exception {
    setTimezone("America/New_York");
    BlackoutResponse created = create("2026-07-01T10:00", "2026-07-01T11:00");
    assertEquals(Instant.parse("2026-07-01T14:00:00Z"), dbInstant(created.id(), "start_at"));
    assertEquals(Instant.parse("2026-07-01T15:00:00Z"), dbInstant(created.id(), "end_at"));

    setTimezone("Europe/Berlin");
    BlackoutResponse rendered = list().get(0);
    assertEquals(created.id(), rendered.id());
    assertEquals("2026-07-01T16:00", rendered.start());
    assertEquals("2026-07-01T17:00", rendered.end());
    assertEquals(Instant.parse("2026-07-01T14:00:00Z"), dbInstant(created.id(), "start_at"));
  }

  @Test
  void invalidOrMissingHostTimezoneIsExplicit500WithoutFallback() {
    BlackoutResponse created = create("2026-07-01T10:00", "2026-07-01T11:00");

    setTimezone("Not/AZone");
    assertProblem(500, HttpRequest.GET(PATH), "timezone");
    assertProblem(
        500,
        HttpRequest.POST(PATH, new BlackoutRequest("2026-07-01T12:00", "2026-07-01T13:00")),
        "timezone");
    assertProblem(
        500,
        HttpRequest.PUT(
            PATH + "/" + created.id(), new BlackoutRequest("2026-07-01T12:00", "2026-07-01T13:00")),
        "timezone");
    HttpResponse<?> deleted =
        client.toBlocking().exchange(HttpRequest.DELETE(PATH + "/" + created.id()));
    assertEquals(204, deleted.code());

    setTimezone(" ");
    assertProblem(500, HttpRequest.GET(PATH), "timezone");

    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      statement.executeUpdate("DELETE FROM host_settings");
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
    assertProblem(500, HttpRequest.GET(PATH), "timezone");
  }

  @Test
  void activeBookingOverlapIs409AndTouchingOrCancelledIsAllowed() throws Exception {
    LocalDate weekday = nextWeekday();
    List<Instant> slots = slots(weekday);
    assertFalse(slots.isEmpty());
    Instant slot = slots.get(0);
    Instant slotEnd = slot.plus(Duration.ofMinutes(30));

    BookingResponse booking =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.POST(
                    "/api/bookings",
                    new CreateBookingRequest(
                        slot.toString(), QUICK_CHAT_ID, "Ada Lovelace", "ada@example.com")),
                BookingResponse.class);

    assertProblem(
        409,
        HttpRequest.POST(
            PATH,
            new BlackoutRequest(
                local(slot.minus(Duration.ofMinutes(15))),
                local(slot.plus(Duration.ofMinutes(15))))),
        "active booking");
    assertEquals(0, blackoutCount());
    BookingResponse stillActive =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.GET("/api/bookings/" + booking.cancellationToken()),
                BookingResponse.class);
    assertEquals("active", stillActive.state());

    BlackoutResponse touchingEnd = create(local(slot.minus(Duration.ofMinutes(30))), local(slot));
    BlackoutResponse touchingStart =
        create(local(slotEnd), local(slotEnd.plus(Duration.ofMinutes(30))));
    assertTrue(touchingEnd.id() > 0);
    assertTrue(touchingStart.id() > 0);

    BlackoutResponse far = create("2026-07-10T10:00", "2026-07-10T11:00");
    assertProblem(
        409,
        HttpRequest.PUT(
            PATH + "/" + far.id(),
            new BlackoutRequest(
                local(slot.minus(Duration.ofMinutes(15))),
                local(slot.plus(Duration.ofMinutes(15))))),
        "active booking");
    assertTrue(
        list().stream()
            .anyMatch(row -> row.id() == far.id() && row.start().equals("2026-07-10T10:00")));

    Instant secondSlot = slots.get(slots.size() - 1);
    BookingResponse cancellable =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.POST(
                    "/api/bookings",
                    new CreateBookingRequest(
                        secondSlot.toString(), QUICK_CHAT_ID, "Grace Hopper", "grace@example.com")),
                BookingResponse.class);
    client
        .toBlocking()
        .retrieve(
            HttpRequest.create(
                HttpMethod.POST, "/api/bookings/" + cancellable.cancellationToken() + "/cancel"),
            BookingResponse.class);
    BlackoutResponse overCancelled =
        create(
            local(secondSlot.minus(Duration.ofMinutes(15))),
            local(secondSlot.plus(Duration.ofMinutes(45))));
    assertTrue(overCancelled.id() > 0);
  }

  @Test
  void overlappingBlackoutsAreAllowed() {
    BlackoutResponse first = create("2026-07-01T10:00", "2026-07-01T12:00");
    BlackoutResponse second = create("2026-07-01T10:00", "2026-07-01T12:00");
    BlackoutResponse third = create("2026-07-01T11:00", "2026-07-01T13:00");
    assertFalse(first.id() == second.id());
    assertFalse(second.id() == third.id());
    assertEquals(3, list().size());
  }

  @Test
  void blackoutsDoNotAffectSlotsOrBookingBehaviour() {
    LocalDate weekday = nextWeekday();
    List<Instant> before = slots(weekday);
    assertFalse(before.isEmpty());

    BlackoutResponse blackout =
        create(
            weekday.atStartOfDay().format(LOCAL), weekday.plusDays(1).atStartOfDay().format(LOCAL));
    assertEquals(before, slots(weekday));

    BlackoutResponse updated = update(blackout.id(), "2026-07-01T10:00", "2026-07-01T12:00");
    assertEquals(blackout.id(), updated.id());
    assertEquals(before, slots(weekday));

    BookingResponse booking =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.POST(
                    "/api/bookings",
                    new CreateBookingRequest(
                        before.get(0).toString(),
                        QUICK_CHAT_ID,
                        "Ada Lovelace",
                        "ada@example.com")),
                BookingResponse.class);
    assertEquals("active", booking.state());

    HttpResponse<?> deleted =
        client.toBlocking().exchange(HttpRequest.DELETE(PATH + "/" + blackout.id()));
    assertEquals(204, deleted.code());

    BookingResponse surviving =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.GET("/api/bookings/" + booking.cancellationToken()),
                BookingResponse.class);
    assertEquals("active", surviving.state());
    List<HostBookingResponse> hostBookings =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.GET("/api/bookings"),
                new GenericArgument<List<HostBookingResponse>>() {});
    assertTrue(
        hostBookings.stream()
            .anyMatch(
                row -> row.guestEmail().equals("ada@example.com") && row.state().equals("active")));
  }

  @Test
  void existingBookingSurvivesNonConflictingBlackoutChanges() {
    LocalDate weekday = nextWeekday();
    List<Instant> slots = slots(weekday);
    BookingResponse booking =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.POST(
                    "/api/bookings",
                    new CreateBookingRequest(
                        slots.get(slots.size() - 1).toString(),
                        QUICK_CHAT_ID,
                        "Ada Lovelace",
                        "ada@example.com")),
                BookingResponse.class);

    BlackoutResponse created = create("2026-07-01T10:00", "2026-07-01T11:00");
    update(created.id(), "2026-07-02T10:00", "2026-07-02T11:00");
    client.toBlocking().exchange(HttpRequest.DELETE(PATH + "/" + created.id()));

    BookingResponse fetched =
        client
            .toBlocking()
            .retrieve(
                HttpRequest.GET("/api/bookings/" + booking.cancellationToken()),
                BookingResponse.class);
    assertEquals("active", fetched.state());
    assertEquals(booking.start(), fetched.start());
    assertEquals(booking.end(), fetched.end());
  }

  // --- helpers -------------------------------------------------------------

  private List<BlackoutResponse> list() {
    return client
        .toBlocking()
        .retrieve(HttpRequest.GET(PATH), new GenericArgument<List<BlackoutResponse>>() {});
  }

  private BlackoutResponse create(String start, String end) {
    HttpResponse<BlackoutResponse> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.POST(PATH, new BlackoutRequest(start, end)), BlackoutResponse.class);
    assertEquals(201, response.code());
    return response.getBody(BlackoutResponse.class).orElseThrow();
  }

  private BlackoutResponse update(long id, String start, String end) {
    HttpResponse<BlackoutResponse> response =
        client
            .toBlocking()
            .exchange(
                HttpRequest.PUT(PATH + "/" + id, new BlackoutRequest(start, end)),
                BlackoutResponse.class);
    assertEquals(200, response.code());
    return response.getBody(BlackoutResponse.class).orElseThrow();
  }

  private List<Instant> slots(LocalDate date) {
    return client
        .toBlocking()
        .retrieve(
            HttpRequest.GET("/api/slots?date=" + date + "&bookingTypeId=" + QUICK_CHAT_ID),
            new GenericArgument<List<Instant>>() {});
  }

  private void setTimezone(String timezone) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("UPDATE host_settings SET timezone = ? WHERE id = 1")) {
      statement.setString(1, timezone);
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new IllegalStateException(e);
    }
  }

  private List<String> blackoutColumns() throws Exception {
    List<String> columns = new ArrayList<>();
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "SELECT column_name FROM information_schema.columns"
                    + " WHERE table_name = 'blackout' ORDER BY ordinal_position");
        ResultSet rs = statement.executeQuery()) {
      while (rs.next()) {
        columns.add(rs.getString(1));
      }
    }
    return columns;
  }

  private int blackoutCount() throws Exception {
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement();
        ResultSet rs = statement.executeQuery("SELECT count(*) FROM blackout")) {
      rs.next();
      return rs.getInt(1);
    }
  }

  private Instant dbInstant(long id, String column) throws Exception {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("SELECT " + column + " FROM blackout WHERE id = ?")) {
      statement.setLong(1, id);
      try (ResultSet rs = statement.executeQuery()) {
        assertTrue(rs.next());
        OffsetDateTime value = rs.getObject(1, OffsetDateTime.class);
        return value.toInstant();
      }
    }
  }

  private void assertRawProblem(String rawJson) {
    assertProblem(
        400, HttpRequest.POST(PATH, rawJson).contentType(MediaType.APPLICATION_JSON_TYPE), null);
  }

  private void assertProblem(
      int status, HttpRequest<?> request, @Nullable String expectedDetailPart) {
    HttpClientResponseException ex =
        assertThrows(
            HttpClientResponseException.class, () -> client.toBlocking().exchange(request));
    assertEquals(
        status, ex.getStatus().getCode(), () -> ex.getResponse().getBody(String.class).orElse(""));
    assertTrue(
        ex.getResponse().getContentType().toString().contains("application/problem+json"),
        () ->
            "content-type was "
                + ex.getResponse().getContentType()
                + " body was "
                + ex.getResponse().getBody(String.class).orElse(""));
    String body = ex.getResponse().getBody(String.class).orElse("");
    assertFalse(body.isBlank());
    assertTrue(body.contains("\"detail\":\""));
    if (expectedDetailPart != null) {
      assertTrue(body.contains(expectedDetailPart), () -> "expected detail in " + body);
    }
  }

  private static String local(Instant instant) {
    return instant.atZone(BERLIN).format(LOCAL);
  }

  private static LocalDate nextWeekday() {
    LocalDate date = LocalDate.now(BERLIN).plusDays(2);
    while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
      date = date.plusDays(1);
    }
    return date;
  }
}
