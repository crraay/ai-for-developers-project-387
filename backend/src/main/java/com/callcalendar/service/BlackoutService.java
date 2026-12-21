package com.callcalendar.service;

import com.callcalendar.api.BlackoutResponse;
import com.callcalendar.domain.HostSettings;
import com.callcalendar.repo.BlackoutRepository;
import com.callcalendar.repo.HostSettingsRepository;
import io.micronaut.core.annotation.Nullable;
import jakarta.inject.Singleton;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;

/**
 * Host-managed blackout CRUD. Request and response bounds are host-local wall-clock values in
 * {@code YYYY-MM-DDTHH:mm} form interpreted in {@code host_settings.timezone}; stored instants are
 * UTC. A missing or invalid configured timezone fails explicitly instead of falling back.
 */
@Singleton
public class BlackoutService {

  private static final DateTimeFormatter FORMATTER =
      DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm", Locale.ROOT)
          .withResolverStyle(ResolverStyle.STRICT);

  private static final String OVERLAP_DETAIL =
      "blackout overlaps an active booking; nothing was saved";

  private final BlackoutRepository repository;
  private final HostSettingsRepository hostSettingsRepository;

  public BlackoutService(
      BlackoutRepository repository, HostSettingsRepository hostSettingsRepository) {
    this.repository = repository;
    this.hostSettingsRepository = hostSettingsRepository;
  }

  public List<BlackoutResponse> list() {
    ZoneId zone = hostZone();
    return repository.findAllOrderedByStart().stream()
        .map(blackout -> BlackoutResponse.from(blackout, zone))
        .toList();
  }

  public BlackoutResponse create(@Nullable String startRaw, @Nullable String endRaw) {
    Range range = parseRange(startRaw, endRaw);
    ZoneId zone = hostZone();
    Instant start = resolve("start", range.start(), zone);
    Instant end = resolve("end", range.end(), zone);
    validateOrder(range, start, end);

    BlackoutRepository.WriteResult result = repository.create(start, end);
    if (result instanceof BlackoutRepository.Saved saved) {
      return BlackoutResponse.from(saved.blackout(), zone);
    }
    if (result instanceof BlackoutRepository.Conflict) {
      throw new BlackoutConflictException(OVERLAP_DETAIL);
    }
    throw new IllegalStateException("blackout create returned not found");
  }

  public BlackoutResponse update(long id, @Nullable String startRaw, @Nullable String endRaw) {
    Range range = parseRange(startRaw, endRaw);
    ZoneId zone = hostZone();
    Instant start = resolve("start", range.start(), zone);
    Instant end = resolve("end", range.end(), zone);
    validateOrder(range, start, end);

    BlackoutRepository.WriteResult result = repository.update(id, start, end);
    if (result instanceof BlackoutRepository.Saved saved) {
      return BlackoutResponse.from(saved.blackout(), zone);
    }
    if (result instanceof BlackoutRepository.Conflict) {
      throw new BlackoutConflictException(OVERLAP_DETAIL);
    }
    throw new BlackoutNotFoundException("no blackout with id " + id);
  }

  public void delete(long id) {
    if (!repository.deleteById(id)) {
      throw new BlackoutNotFoundException("no blackout with id " + id);
    }
  }

  public static String format(Instant instant, ZoneId zone) {
    return FORMATTER.format(instant.atZone(zone));
  }

  private ZoneId hostZone() {
    HostSettings settings;
    try {
      settings = hostSettingsRepository.findSingle();
    } catch (IllegalStateException e) {
      throw new HostTimezoneException("host timezone is not configured", e);
    }
    String timezone = settings.timezone();
    if (timezone == null || timezone.isBlank()) {
      throw new HostTimezoneException("host timezone is not configured");
    }
    try {
      return ZoneId.of(timezone);
    } catch (DateTimeException e) {
      throw new HostTimezoneException("host timezone is invalid: " + timezone, e);
    }
  }

  private static Range parseRange(@Nullable String startRaw, @Nullable String endRaw) {
    return new Range(parseLocal("start", startRaw), parseLocal("end", endRaw));
  }

  private static LocalDateTime parseLocal(String field, @Nullable String raw) {
    if (raw == null || raw.isBlank()) {
      throw new InvalidRequestException(field + " is required in format YYYY-MM-DDTHH:mm");
    }
    try {
      return LocalDateTime.parse(raw, FORMATTER);
    } catch (DateTimeException e) {
      throw new InvalidRequestException(field + " must be in format YYYY-MM-DDTHH:mm");
    }
  }

  private static Instant resolve(String field, LocalDateTime local, ZoneId zone) {
    ZonedDateTime zoned = local.atZone(zone);
    if (!zoned.toLocalDateTime().equals(local)) {
      throw new InvalidRequestException(
          field + " does not exist in the host timezone (DST spring-forward gap): " + local);
    }
    return zoned.toInstant();
  }

  private static void validateOrder(Range range, Instant start, Instant end) {
    if (!range.end().isAfter(range.start())) {
      throw new InvalidRequestException("end must be after start");
    }
    if (!end.isAfter(start)) {
      throw new InvalidRequestException("end must be after start");
    }
  }

  private record Range(LocalDateTime start, LocalDateTime end) {}
}
