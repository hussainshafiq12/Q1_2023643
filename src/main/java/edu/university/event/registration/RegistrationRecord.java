package edu.university.event.registration;

import java.time.Instant;

/** An immutable confirmation created only when a session accepts a registration. */
public record RegistrationRecord(String participantId, String sessionId, Instant registeredAt) {
}
