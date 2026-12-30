package com.callcalendar.service;

/** No blackout exists for the supplied id. */
public class BlackoutNotFoundException extends RuntimeException {

  public BlackoutNotFoundException(String message) {
    super(message);
  }
}
