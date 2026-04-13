package org.dromara.wework.sdk;

import lombok.Getter;

/**
 * Exception thrown by WeCom Finance SDK operations.
 * <p>
 * Wraps native SDK error codes with human-readable messages.
 */
@Getter
public class WeComSdkException extends RuntimeException {

    private final int errorCode;

    public WeComSdkException(int errorCode, String message) {
        super(formatMessage(errorCode, message));
        this.errorCode = errorCode;
    }

    public WeComSdkException(int errorCode, String message, Throwable cause) {
        super(formatMessage(errorCode, message), cause);
        this.errorCode = errorCode;
    }

    private static String formatMessage(int errorCode, String message) {
        return String.format("[errorCode=%d] %s", errorCode, message);
    }
}