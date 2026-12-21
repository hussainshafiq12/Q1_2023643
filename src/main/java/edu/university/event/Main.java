package edu.university.event;

import edu.university.event.participant.Participant;
import edu.university.event.registration.RegistrationRecord;
import edu.university.event.registration.RegistrationService;
import edu.university.event.session.Session;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Runs a console demonstration of concurrent registration. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Session java = new Session("S1", "Java Concurrency", 2);
        Session testing = new Session("S2", "Automated Testing", 3);

        Participant amina = new Participant("P1", "Amina");
        Participant bilal = new Participant("P2", "Bilal");
        Participant hina = new Participant("P3", "Hina");
        Participant omar = new Participant("P4", "Omar");

        List<Attempt> attempts = List.of(
                new Attempt(amina, java),
                new Attempt(bilal, java),
                new Attempt(hina, java),
                new Attempt(omar, java),
                new Attempt(amina, testing),
                new Attempt(amina, testing),
                new Attempt(hina, testing)
        );

        System.out.println("Submitting seven registration requests to three workers.");
        try (RegistrationService service = new RegistrationService(3)) {
            List<CompletableFuture<Void>> results = attempts.stream()
                    .map(attempt -> service.submit(attempt.participant(), attempt.session())
                            .thenAccept(status -> System.out.printf("%-6s | %-18s | %s%n",
                                    attempt.participant().name(), attempt.session().title(), status)))
                    .toList();

            // Submit the entire batch before waiting for all result messages.
            CompletableFuture.allOf(results.toArray(CompletableFuture<?>[]::new)).join();
        }

        printRecords(java);
        printRecords(testing);
    }

    private static void printRecords(Session session) {
        List<RegistrationRecord> records = session.registrations();
        System.out.printf("%n%s (%s) has %d/%d seats taken.%n",
                session.title(), session.id(), records.size(), session.capacity());
        for (RegistrationRecord record : records) {
            System.out.printf("  %s registered for %s at %s%n",
                    record.participantId(), record.sessionId(), record.registeredAt());
        }
    }

    private record Attempt(Participant participant, Session session) {
    }
}
