package com.recruitflow.integration.document;

import org.springframework.stereotype.Component;

import java.util.concurrent.Callable;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe mutex lock coordinating concurrent DOCX/PDF document reads, rewrites, and PDF rendering.
 * Replaces the file-based lock_util.py mutex from the original blueprint.
 */
@Component
public class DocumentLockService {

    private final ReentrantLock lock = new ReentrantLock(true);

    public <T> T executeLocked(Callable<T> task) {
        lock.lock();
        try {
            return task.call();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Document processing failed under lock: " + e.getMessage(), e);
        } finally {
            lock.unlock();
        }
    }
}
