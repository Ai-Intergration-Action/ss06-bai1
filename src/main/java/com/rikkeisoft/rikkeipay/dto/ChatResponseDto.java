package com.rikkeisoft.rikkeipay.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO phản hồi kết quả từ Trợ lý ảo RikkeiPay AI Banking Agent.
 *
 * @param conversationId    Mã phiên hội thoại duy nhất
 * @param reply             Câu trả lời bằng ngôn ngữ tự nhiên từ AI Assistant
 * @param toolExecuted      Cờ đánh dấu có thực thi Tool Function Calling hay không
 * @param toolName          Tên công cụ đã được gọi (VD: 'bankTransferTool')
 * @param missingSlots      Danh sách các thông tin còn thiếu đang chờ người dùng cung cấp (Slot Filling)
 * @param isCompleted       Đánh dấu giao dịch đã hoàn tất hay đang chờ thêm thông tin
 * @param transactionResult Kết quả chi tiết của giao dịch Core Banking (nếu có)
 * @param modelUsed         Mô hình LLM được sử dụng (VD: 'google/gemini-2.5-flash')
 * @param timestamp         Thời điểm xử lý xong
 */
public record ChatResponseDto(
        String conversationId,
        String reply,
        boolean toolExecuted,
        String toolName,
        List<String> missingSlots,
        boolean isCompleted,
        TransferResponse transactionResult,
        String modelUsed,
        LocalDateTime timestamp
) {
    public static ChatResponseDto of(String conversationId, String reply, boolean toolExecuted, String toolName,
                                     List<String> missingSlots, boolean isCompleted, TransferResponse transactionResult, String modelUsed) {
        return new ChatResponseDto(conversationId, reply, toolExecuted, toolName, missingSlots, isCompleted, transactionResult, modelUsed, LocalDateTime.now());
    }
}
