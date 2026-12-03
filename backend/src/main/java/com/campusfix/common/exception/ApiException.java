package com.campusfix.common.exception;

import lombok.Getter;

/**
 * Base class for all business exceptions.
 * GlobalExceptionHandler turns it into an ErrorResponse with the right HTTP status.
 */
@Getter
public abstract class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    protected ApiException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
