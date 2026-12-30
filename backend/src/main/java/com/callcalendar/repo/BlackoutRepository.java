package com.callcalendar.repo;

import com.callcalendar.domain.Blackout;
import jakarta.inject.Singleton;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Reads and writes the {@code blackout} table. Instants are bound and read as UTC explicitly so
 * persistence never depends on the JVM default timezone. Creates and updates also enforce the
 * active-booking overlap invariant inside one transaction that locks the booking table.
 */
@Singleton
public class BlackoutRepository {

  private static final String BLACKOUT_COLUMNS = "id, start_at, end_at";

  private static final String LOCK_BOOKING = "LOCK TABLE booking IN SHARE MODE";

  private static final String ACTIVE_BOOKING_OVERLAP =
      "SELECT 1 FROM booking WHERE state = 'active'"
          + " AND tstzrange(start_at, end_at, '[)') && tstzrange(?, ?, '[)') LIMIT 1";

  private static final String INSERT_BLACKOUT =
      "INSERT INTO blackout (start_at, end_at) VALUES (?, ?) RETURNING id";

  private static final String UPDATE_BLACKOUT =
      "UPDATE blackout SET start_at = ?, end_at = ? WHERE id = ?";

  private final DataSource dataSource;

  public BlackoutRepository(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  public List<Blackout> findAllOrderedByStart() {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "SELECT " + BLACKOUT_COLUMNS + " FROM blackout ORDER BY start_at ASC, id ASC");
        ResultSet rs = statement.executeQuery()) {
      List<Blackout> blackouts = new ArrayList<>();
      while (rs.next()) {
        blackouts.add(read(rs));
      }
      return blackouts;
    } catch (SQLException e) {
      throw new IllegalStateException("failed to read blackout", e);
    }
  }

  public Optional<Blackout> findById(long id) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "SELECT " + BLACKOUT_COLUMNS + " FROM blackout WHERE id = ?")) {
      statement.setLong(1, id);
      try (ResultSet rs = statement.executeQuery()) {
        return rs.next() ? Optional.of(read(rs)) : Optional.empty();
      }
    } catch (SQLException e) {
      throw new IllegalStateException("failed to read blackout", e);
    }
  }

  public WriteResult create(Instant start, Instant end) {
    return write(false, 0, start, end);
  }

  public WriteResult update(long id, Instant start, Instant end) {
    return write(true, id, start, end);
  }

  public boolean deleteById(long id) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("DELETE FROM blackout WHERE id = ?")) {
      statement.setLong(1, id);
      return statement.executeUpdate() > 0;
    } catch (SQLException e) {
      throw new IllegalStateException("failed to delete blackout", e);
    }
  }

  private WriteResult write(boolean updating, long id, Instant start, Instant end) {
    try (Connection connection = dataSource.getConnection()) {
      connection.setAutoCommit(false);
      try {
        try (PreparedStatement lock = connection.prepareStatement(LOCK_BOOKING)) {
          lock.executeUpdate();
        }
        if (updating && !existsForUpdate(connection, id)) {
          connection.rollback();
          return new NotFound();
        }
        if (hasActiveBookingOverlap(connection, start, end)) {
          connection.rollback();
          return new Conflict();
        }
        Blackout saved =
            updating ? updateRow(connection, id, start, end) : insertRow(connection, start, end);
        connection.commit();
        return new Saved(saved);
      } catch (SQLException e) {
        rollbackQuietly(connection, e);
        throw new IllegalStateException("failed to save blackout", e);
      }
    } catch (SQLException e) {
      throw new IllegalStateException("failed to save blackout", e);
    }
  }

  private static boolean existsForUpdate(Connection connection, long id) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement("SELECT id FROM blackout WHERE id = ? FOR UPDATE")) {
      statement.setLong(1, id);
      try (ResultSet rs = statement.executeQuery()) {
        return rs.next();
      }
    }
  }

  private static boolean hasActiveBookingOverlap(Connection connection, Instant start, Instant end)
      throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(ACTIVE_BOOKING_OVERLAP)) {
      statement.setObject(1, utc(start));
      statement.setObject(2, utc(end));
      try (ResultSet rs = statement.executeQuery()) {
        return rs.next();
      }
    }
  }

  private static Blackout insertRow(Connection connection, Instant start, Instant end)
      throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(INSERT_BLACKOUT)) {
      statement.setObject(1, utc(start));
      statement.setObject(2, utc(end));
      try (ResultSet rs = statement.executeQuery()) {
        if (!rs.next()) {
          throw new SQLException("blackout insert returned no id");
        }
        return new Blackout(rs.getLong(1), start, end);
      }
    }
  }

  private static Blackout updateRow(Connection connection, long id, Instant start, Instant end)
      throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(UPDATE_BLACKOUT)) {
      statement.setObject(1, utc(start));
      statement.setObject(2, utc(end));
      statement.setLong(3, id);
      if (statement.executeUpdate() == 0) {
        throw new SQLException("blackout disappeared during update: " + id);
      }
      return new Blackout(id, start, end);
    }
  }

  private static void rollbackQuietly(Connection connection, SQLException cause) {
    try {
      connection.rollback();
    } catch (SQLException rollbackError) {
      cause.addSuppressed(rollbackError);
    }
  }

  private static OffsetDateTime utc(Instant instant) {
    return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
  }

  private static Blackout read(ResultSet rs) throws SQLException {
    OffsetDateTime start = rs.getObject("start_at", OffsetDateTime.class);
    OffsetDateTime end = rs.getObject("end_at", OffsetDateTime.class);
    if (start == null || end == null) {
      throw new SQLException("blackout bounds are required");
    }
    return new Blackout(rs.getLong("id"), start.toInstant(), end.toInstant());
  }

  /** Outcome of a create/update transaction: saved row, missing update target, or overlap. */
  public sealed interface WriteResult permits Saved, NotFound, Conflict {}

  public record Saved(Blackout blackout) implements WriteResult {}

  public record NotFound() implements WriteResult {}

  public record Conflict() implements WriteResult {}
}
