package com.studyflow.patterns.strategy;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Cancellable one-shot scheduling on a single daemon thread. Tasks run off the JavaFX thread, so
 * they may only call the (thread-safe) {@link NotificationPresenter}. Finished and cancelled tasks
 * are removed, so nothing accumulates.
 */
public final class NotificationScheduler implements AutoCloseable {

    private record Entry(Object owner, ScheduledFuture<?> future) {
    }

    private final ScheduledThreadPoolExecutor executor;
    private final Map<UUID, Entry> pending = new ConcurrentHashMap<>();

    public NotificationScheduler() {
        executor = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "studyflow-notifications");
            thread.setDaemon(true);
            return thread;
        });
        executor.setRemoveOnCancelPolicy(true);
    }

    /** Schedules {@code task} after {@code delay}; a task already pending under {@code key} is replaced. */
    public void schedule(Object owner, UUID key, Duration delay, Runnable task) {
        Objects.requireNonNull(owner);
        Objects.requireNonNull(key);
        Objects.requireNonNull(task);
        cancel(key);
        ScheduledFuture<?> future;
        try {
            future = executor.schedule(() -> {
                pending.remove(key);
                try {
                    task.run();
                } catch (RuntimeException exception) {
                    exception.printStackTrace(System.err);
                }
            }, Math.max(0, delay.toMillis()), TimeUnit.MILLISECONDS);
        } catch (java.util.concurrent.RejectedExecutionException closed) {
            return; // scheduler already closed: the application is shutting down
        }
        Entry entry = new Entry(owner, future);
        pending.put(key, entry);
        if (future.isDone()) {
            pending.remove(key, entry);
        }
    }

    public boolean cancel(UUID key) {
        Entry entry = pending.remove(key);
        return entry != null && entry.future().cancel(false);
    }

    public void cancelOwner(Object owner) {
        pending.entrySet().removeIf(item -> {
            if (item.getValue().owner() == owner) {
                item.getValue().future().cancel(false);
                return true;
            }
            return false;
        });
    }

    public int pendingCount() {
        return pending.size();
    }

    @Override
    public void close() {
        pending.clear();
        executor.shutdownNow();
    }
}
