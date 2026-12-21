package edu.university.event.participant;

/** A participant has a stable ID and a display name. */
public record Participant(String id, String name) {
    public Participant {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Participant ID and name are required.");
        }
    }
}
