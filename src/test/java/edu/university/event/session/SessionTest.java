package edu.university.event.session;

import edu.university.event.participant.Participant;
import edu.university.event.registration.RegistrationRecord;
import edu.university.event.registration.RegistrationStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SessionTest {
    @Test
    void validRegistrationCreatesRecord() {
        Session session = new Session("S1", "Java Concurrency", 2);

        assertEquals(RegistrationStatus.REGISTERED, session.register(new Participant("P1", "Amina")));

        assertEquals(1, session.registrations().size());
        RegistrationRecord record = session.registrations().get(0);
        assertEquals("P1", record.participantId());
        assertEquals("S1", record.sessionId());
        assertNotNull(record.registeredAt());
    }

    @Test
    void duplicateParticipantIdCannotTakeAnotherSeat() {
        Session session = new Session("S1", "Java Concurrency", 2);

        assertEquals(RegistrationStatus.REGISTERED, session.register(new Participant("P1", "Amina")));
        assertEquals(RegistrationStatus.DUPLICATE, session.register(new Participant("P1", "Amina Khan")));
        assertEquals(1, session.registrations().size());
    }

    @Test
    void rejectsNewParticipantWhenSessionIsFull() {
        Session session = new Session("S1", "Java Concurrency", 1);

        assertEquals(RegistrationStatus.REGISTERED, session.register(new Participant("P1", "Amina")));
        assertEquals(RegistrationStatus.SESSION_FULL, session.register(new Participant("P2", "Bilal")));
        assertEquals(1, session.registrations().size());
    }
}
