package br.com.jpcchaves.transactionaloutboxpattern_emailservice.exception;

/**
 * Signals that an event can never be processed successfully (e.g. malformed payload).
 * Listed in {@code @RetryableTopic#exclude} so the message goes straight to the DLQ
 * instead of consuming retry attempts.
 */
public class NonRetryableEventException extends RuntimeException {

    public NonRetryableEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
