package com.callcalendar.api;

import com.callcalendar.domain.SlotUnavailableException;
import com.callcalendar.service.BlackoutConflictException;
import com.callcalendar.service.BlackoutNotFoundException;
import com.callcalendar.service.BookingNotFoundException;
import com.callcalendar.service.BookingTypeNotFoundException;
import com.callcalendar.service.HostTimezoneException;
import com.callcalendar.service.InvalidRequestException;
import com.callcalendar.service.RecurringWindowNotFoundException;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Error;
import io.micronaut.http.exceptions.HttpStatusException;
import jakarta.inject.Singleton;

/**
 * Maps domain errors to RFC 7807 problem+json responses. Must be a @Controller: Micronaut
 * registers @Error methods as error routes, which are only collected from controller beans (global
 * = true makes them match exceptions from every route).
 */
@Controller
@Singleton
public class ApiExceptionHandler {

  public static final MediaType PROBLEM_JSON = MediaType.of("application/problem+json");

  @Error(exception = SlotUnavailableException.class, global = true)
  public HttpResponse<ProblemDetail> slotUnavailable(SlotUnavailableException e) {
    return problem(HttpStatus.CONFLICT, "Slot no longer available", detail(e));
  }

  @Error(exception = BookingNotFoundException.class, global = true)
  public HttpResponse<ProblemDetail> bookingNotFound(BookingNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "Booking not found", detail(e));
  }

  @Error(exception = BookingTypeNotFoundException.class, global = true)
  public HttpResponse<ProblemDetail> bookingTypeNotFound(BookingTypeNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "Booking type not found", detail(e));
  }

  @Error(exception = RecurringWindowNotFoundException.class, global = true)
  public HttpResponse<ProblemDetail> recurringWindowNotFound(RecurringWindowNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "Recurring window not found", detail(e));
  }

  @Error(exception = InvalidRequestException.class, global = true)
  public HttpResponse<ProblemDetail> invalidRequest(InvalidRequestException e) {
    return problem(HttpStatus.BAD_REQUEST, "Invalid request", detail(e));
  }

  @Error(exception = BlackoutNotFoundException.class, global = true)
  public HttpResponse<ProblemDetail> blackoutNotFound(BlackoutNotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "Blackout not found", detail(e));
  }

  @Error(exception = BlackoutConflictException.class, global = true)
  public HttpResponse<ProblemDetail> blackoutConflict(BlackoutConflictException e) {
    return problem(HttpStatus.CONFLICT, "Blackout conflicts with active booking", detail(e));
  }

  @Error(exception = HostTimezoneException.class, global = true)
  public HttpResponse<ProblemDetail> hostTimezone(HostTimezoneException e) {
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Host timezone misconfigured", detail(e));
  }

  @Error(exception = HttpStatusException.class, global = true)
  public HttpResponse<ProblemDetail> httpStatus(HttpStatusException e) {
    HttpStatus status = e.getStatus();
    String detail =
        status.getCode() == HttpStatus.BAD_REQUEST.getCode()
            ? "request body is missing or unreadable"
            : detail(e);
    return problem(status, status.getReason(), detail);
  }

  private static String detail(RuntimeException e) {
    String message = e.getMessage();
    return message != null ? message : "";
  }

  private static HttpResponse<ProblemDetail> problem(
      HttpStatus status, String title, String detail) {
    return HttpResponse.<ProblemDetail>status(status)
        .contentType(PROBLEM_JSON)
        .body(new ProblemDetail("about:blank", title, status.getCode(), detail));
  }
}
