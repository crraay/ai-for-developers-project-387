package com.callcalendar.service;

/** The host timezone setting is missing or not a valid IANA zone. */
public class HostTimezoneException extends RuntimeException {

  public HostTimezoneException(String message) {
    super(message);
  }

  public HostTimezoneException(String message, Throwable cause) {
    super(message, cause);
  }
}
