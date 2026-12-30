package com.ishaangupta.taskapi;

/** Exception carrying an HTTP status and a stable error code for API clients. */
public class ApiException extends RuntimeException {
    private final int httpStatus;
    private final String code;

    public ApiException(int httpStatus, String code, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public static ApiException validation(String message) {
        return new ApiException(400, "VALIDATION_ERROR", message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(404, "NOT_FOUND", message);
    }

    public int getHttpStatus() { return httpStatus; }
    public String getCode() { return code; }
}
