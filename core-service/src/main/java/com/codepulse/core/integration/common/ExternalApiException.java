package com.codepulse.core.integration.common;

public class ExternalApiException extends RuntimeException {

    private final boolean retryable;
    private final Integer httpStatus;
    private final String code;

    public ExternalApiException(String code, String message, boolean retryable, Integer httpStatus, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.retryable = retryable;
        this.httpStatus = httpStatus;
    }

    public ExternalApiException(String code, String message, boolean retryable, Integer httpStatus) {
        this(code, message, retryable, httpStatus, null);
    }

    public boolean isRetryable() {
        return retryable;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }
}
