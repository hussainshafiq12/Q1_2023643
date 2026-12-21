package edu.university.event.session;

import edu.university.event.participant.Participant;
import edu.university.event.registration.RegistrationRecord;
import edu.university.event.registration.RegistrationStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/** Holds one session's capacity and accepted registrations. */
public final class Session {
    private final String id;
    private final String title;
    private final int capacity;
    private final List<RegistrationRecord> registrations = new ArrayList<>();
    private final ReentrantLock lock = new ReentrantLock();

    public Session(String id, String title, int capacity) {
        if (id == null || id.isBlank() || title == null || title.isBlank()) {
            throw new IllegalArgumentException("Session ID and title are required.");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Session capacity must be positive.");
        }
        this.id = id;
        this.title = title;
        this.capacity = capacity;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public int capacity() {
        return capacity;
    }

    public RegistrationStatus register(Participant participant) {
        Objects.requireNonNull(participant, "participant");
        lock.lock();
        try {
            for (RegistrationRecord record : registrations) {
                if (record.participantId().equals(participant.id())) {
                    return RegistrationStatus.DUPLICATE;
                }
            }
            if (registrations.size() >= capacity) {
                return RegistrationStatus.SESSION_FULL;
            }
            registrations.add(new RegistrationRecord(participant.id(), id, Instant.now()));
            return RegistrationStatus.REGISTERED;
        } finally {
            lock.unlock();
        }
    }

    public List<RegistrationRecord> registrations() {
        lock.lock();
        try {
            return List.copyOf(registrations);
        } finally {
            lock.unlock();
        }
    }
}
