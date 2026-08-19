package com.rikkeisoft.rikkeipay.dto;

import java.time.LocalDateTime;

/**
 * Lớp vỏ bọc chuẩn hóa (Envelope) cho toàn bộ REST API của RikkeiPay Assistant Suite.
 *
 * @param <T> Kiểu dữ liệu payload
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        LocalDateTime timestamp
) {
    public static <T> ApiResponse<T> success(T data, String message) {
        return new ApiResponse<>(true, message, data, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> failed(String message) {
        return new ApiResponse<>(false, message, null, LocalDateTime.now());
    }
}
