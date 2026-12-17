package fr.bsf.passeport.presentation.error;

import java.time.Instant;

/**
 * Common error format, same shape as {@code bsf-auth}: {@code { timestamp, status, code, message, path }}.
 * Never contains a stack trace.
 */
public record ApiError(Instant timestamp, int status, String code, String message, String path) {
}