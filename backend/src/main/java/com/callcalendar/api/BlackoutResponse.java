package com.callcalendar.api;

import com.callcalendar.domain.Blackout;
import com.callcalendar.service.BlackoutService;
import io.micronaut.serde.annotation.Serdeable;
import java.time.ZoneId;

/**
 * A blackout as the host edits it: database id and host-local {@code YYYY-MM-DDTHH:mm} bounds
 * rendered in the host's currently configured timezone.
 */
@Serdeable
public record BlackoutResponse(long id, String start, String end) {

  public static BlackoutResponse from(Blackout blackout, ZoneId zone) {
    return new BlackoutResponse(
        blackout.id(),
        BlackoutService.format(blackout.start(), zone),
        BlackoutService.format(blackout.end(), zone));
  }
}
