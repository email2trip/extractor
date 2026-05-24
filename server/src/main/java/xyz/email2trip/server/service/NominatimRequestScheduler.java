package xyz.email2trip.server.service;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import xyz.email2trip.server.config.NominatimProperties;

import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class NominatimRequestScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(NominatimRequestScheduler.class);

    private final NominatimProperties properties;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "nominatim-geocoder");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicLong nextScheduledRequestAtMillis = new AtomicLong(0L);

    public NominatimRequestScheduler(NominatimProperties properties) {
        this.properties = properties;
    }

    public <T> Optional<T> submit(String description, Callable<Optional<T>> task) {
        long delayMillis = reserveDelayMillis();
        Future<Optional<T>> future;
        try {
            future = executor.schedule(task, delayMillis, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException exception) {
            LOGGER.warn("Nominatim executor rejected request for {}.", description);
            return Optional.empty();
        }
        try {
            return future.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Nominatim request interrupted for {}.", description);
            return Optional.empty();
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            LOGGER.warn("Nominatim request failed for {}: {}",
                    description, cause == null ? exception.getMessage() : cause.getMessage());
            return Optional.empty();
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    private long reserveDelayMillis() {
        long intervalMillis = properties.minRequestInterval().toMillis();
        while (true) {
            long now = System.currentTimeMillis();
            long current = nextScheduledRequestAtMillis.get();
            long scheduledAt = Math.max(current, now);
            long nextScheduledAt = scheduledAt + intervalMillis;
            if (nextScheduledRequestAtMillis.compareAndSet(current, nextScheduledAt)) {
                return Math.max(0L, scheduledAt - now);
            }
        }
    }

}
