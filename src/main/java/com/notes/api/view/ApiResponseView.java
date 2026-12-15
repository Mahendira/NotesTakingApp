package com.notes.api.view;

public record ApiResponseView<T>(
        boolean success,
        String message,
        T data
) {
    public static <T> ApiResponseView<T> ok(String message, T data) {
        return new ApiResponseView<>(true, message, data);
    }

    public static <T> ApiResponseView<T> error(String message) {
        return new ApiResponseView<>(false, message, null);
    }
}
