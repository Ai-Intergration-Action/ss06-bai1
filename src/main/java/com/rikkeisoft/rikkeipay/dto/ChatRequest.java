package com.rikkeisoft.rikkeipay.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO yêu cầu gửi tin nhắn trò chuyện đến AI Banking Agent.
 *
 * @param prompt         Câu lệnh hoặc tin nhắn bằng ngôn ngữ tự nhiên từ người dùng
 * @param conversationId Mã phiên hội thoại duy nhất để lưu trữ ngữ cảnh Chat Memory (mặc định: 'default-session')
 */
public record ChatRequest(
        @NotBlank(message = "Nội dung yêu cầu (prompt) không được để trống")
        String prompt,

        String conversationId
) {
    public ChatRequest(String prompt) {
        this(prompt, "default-session");
    }
}
