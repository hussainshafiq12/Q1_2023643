package edu.university.event.registration;

import edu.university.event.participant.Participant;
import edu.university.event.session.Session;

import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;

/** Queues registration requests and processes them on a fixed pool of workers. */
public final class RegistrationService implements AutoCloseable {
    private static final RegistrationRequest STOP = new RegistrationRequest(null, null, null);

    private final BlockingQueue<RegistrationRequest> queue = new LinkedBlockingQueue<>();
    private final ExecutorService workers;
    private final int workerCount;
    private boolean closed;

    public RegistrationService(int workerCount) {
        if (workerCount < 1) {
            throw new IllegalArgumentException("Worker count must be positive.");
        }
        this.workerCount = workerCount;
        workers = Executors.newFixedThreadPool(workerCount);
        for (int worker = 0; worker < workerCount; worker++) {
            workers.execute(this::processRequests);
        }
    }

    /** The caller is the producer. It gets a future as soon as its request is queued. */
    public synchronized CompletableFuture<RegistrationStatus> submit(Participant participant, Session session) {
        Objects.requireNonNull(participant, "participant");
        Objects.requireNonNull(session, "session");
        if (closed) {
            return CompletableFuture.failedFuture(new RejectedExecutionException("Registration service is closed."));
        }

        CompletableFuture<RegistrationStatus> result = new CompletableFuture<>();
        queue.add(new RegistrationRequest(participant, session, result));
        return result;
    }

    private void processRequests() {
        try {
            // Each worker is a consumer. It waits here when the queue is empty.
            RegistrationRequest request = queue.take();
            while (request != STOP) {
                process(request);
                request = queue.take();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void process(RegistrationRequest request) {
        try {
            request.result().complete(request.session().register(request.participant()));
        } catch (RuntimeException failure) {
            request.result().completeExceptionally(failure);
        }
    }

    /** Starts an orderly shutdown. Accepted requests still complete their futures. */
    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;

        // The stop signals go behind all accepted requests. Each worker takes one and exits.
        for (int worker = 0; worker < workerCount; worker++) {
            queue.add(STOP);
        }
        workers.shutdown();
    }

    private record RegistrationRequest(Participant participant, Session session,
                                       CompletableFuture<RegistrationStatus> result) {
    }
}
