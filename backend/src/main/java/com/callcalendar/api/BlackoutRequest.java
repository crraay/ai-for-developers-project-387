package com.callcalendar.api;

import com.callcalendar.service.InvalidRequestException;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.json.JsonMapper;
import io.micronaut.serde.annotation.Serdeable;
import java.io.IOException;
import java.util.Map;

/**
 * Body of POST/PUT /api/host/blackouts. Bounds are host-local {@code YYYY-MM-DDTHH:mm} values.
 * Fields are nullable because input is untrusted, and raw JSON is checked strictly so missing,
 * null, or non-string fields are rejected instead of being coerced.
 */
@Serdeable
public record BlackoutRequest(@Nullable String start, @Nullable String end) {

  public static BlackoutRequest parse(JsonMapper mapper, @Nullable byte[] rawBody) {
    if (rawBody == null || rawBody.length == 0) {
      throw new InvalidRequestException("request body is required");
    }
    Object decoded;
    try {
      decoded = mapper.readValue(rawBody, Object.class);
    } catch (IOException e) {
      throw new InvalidRequestException("request body must be valid JSON");
    }
    if (!(decoded instanceof Map<?, ?> fields)) {
      throw new InvalidRequestException("request body must be a JSON object");
    }
    return new BlackoutRequest(stringField(fields, "start"), stringField(fields, "end"));
  }

  private static String stringField(Map<?, ?> fields, String name) {
    if (!fields.containsKey(name) || fields.get(name) == null) {
      throw new InvalidRequestException(name + " is required");
    }
    Object value = fields.get(name);
    if (!(value instanceof String text)) {
      throw new InvalidRequestException(name + " must be a string");
    }
    return text;
  }
}
