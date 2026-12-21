package com.callcalendar.service;

/** A blackout would overlap an active booking, so nothing was saved. */
public class BlackoutConflictException extends RuntimeException {

  public BlackoutConflictException(String message) {
    super(message);
  }
}
