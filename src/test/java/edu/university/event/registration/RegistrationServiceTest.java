package edu.university.event.registration;

import edu.university.event.participant.Participant;
import edu.university.event.session.Session;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RegistrationServiceTest {
    @Test
    void participantCanRegisterForMultipleSessions() throws Exception {
        Participant participant = new Participant("P1", "Amina");
        Session java = new Session("S1", "Java Concurrency", 1);
        Session testing = new Session("S2", "Automated Testing", 1);

        try (RegistrationService service = new RegistrationService(2)) {
            CompletableFuture<RegistrationStatus> first = service.submit(participant, java);
            CompletableFuture<RegistrationStatus> second = service.submit(participant, testing);

            assertEquals(RegistrationStatus.REGISTERED, first.get(5, TimeUnit.SECONDS));
            assertEquals(RegistrationStatus.REGISTERED, second.get(5, TimeUnit.SECONDS));
        }

        assertEquals("P1", java.registrations().get(0).participantId());
        assertEquals("P1", testing.registrations().get(0).participantId());
    }

    @Test
    void simultaneousRequestsDoNotExceedCapacity() throws Exception {
        Session session = new Session("S1", "Java Concurrency", 8);

        try (RegistrationService service = new RegistrationService(6)) {
            List<CompletableFuture<RegistrationStatus>> requests = IntStream.range(0, 80)
                    .mapToObj(index -> service.submit(new Participant("P" + index, "Participant " + index), session))
                    .toList();

            waitForAll(requests);

            assertEquals(8, count(requests, RegistrationStatus.REGISTERED));
            assertEquals(72, count(requests, RegistrationStatus.SESSION_FULL));
            assertEquals(8, session.registrations().stream().map(RegistrationRecord::participantId).distinct().count());
        }
    }

    @Test
    void simultaneousRequestsForSameParticipantCreateOnlyOneRecord() throws Exception {
        Session session = new Session("S1", "Java Concurrency", 10);
        Participant participant = new Participant("P1", "Amina");

        try (RegistrationService service = new RegistrationService(6)) {
            List<CompletableFuture<RegistrationStatus>> requests = IntStream.range(0, 40)
                    .mapToObj(index -> service.submit(participant, session))
                    .toList();

            waitForAll(requests);

            assertEquals(1, count(requests, RegistrationStatus.REGISTERED));
            assertEquals(39, count(requests, RegistrationStatus.DUPLICATE));
            assertEquals(1, session.registrations().size());
        }
    }

    @Test
    void closeFinishesAcceptedRequestsAndRejectsNewOnes() throws Exception {
        Session session = new Session("S1", "Java Concurrency", 30);
        List<CompletableFuture<RegistrationStatus>> accepted;

        RegistrationService service = new RegistrationService(2);
        try (service) {
            accepted = IntStream.range(0, 30)
                    .mapToObj(index -> service.submit(new Participant("P" + index, "Participant " + index), session))
                    .toList();
        }

        waitForAll(accepted);
        assertEquals(30, count(accepted, RegistrationStatus.REGISTERED));
        CompletableFuture<RegistrationStatus> rejected = service.submit(new Participant("P31", "Omar"), session);
        ExecutionException failure = assertThrows(ExecutionException.class, () -> rejected.get(5, TimeUnit.SECONDS));
        assertInstanceOf(RejectedExecutionException.class, failure.getCause());
    }

    private static void waitForAll(List<CompletableFuture<RegistrationStatus>> requests) throws Exception {
        CompletableFuture.allOf(requests.toArray(CompletableFuture<?>[]::new)).get(5, TimeUnit.SECONDS);
    }

    private static long count(List<CompletableFuture<RegistrationStatus>> requests, RegistrationStatus status) {
        return requests.stream().map(CompletableFuture::join).filter(result -> result == status).count();
    }
}
