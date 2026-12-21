package com.callcalendar.domain;

import java.time.Instant;

/** A host-managed blackout interval [start, end) stored as UTC instants. */
public record Blackout(long id, Instant start, Instant end) {}
