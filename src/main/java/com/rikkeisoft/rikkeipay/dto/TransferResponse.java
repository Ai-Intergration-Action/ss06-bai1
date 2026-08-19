package com.rikkeisoft.rikkeipay.dto;

import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import java.time.LocalDateTime;

/**
 * Java Record đại diện cho kết quả xử lý giao dịch chuyển khoản từ Core Banking (TransferResponse).
 * Được trả về cho AI Agent để tổng hợp câu trả lời ngôn ngữ tự nhiên phản hồi người dùng.
 *
 * @param transactionId Mã giao dịch duy nhất (Unique Transaction Reference)
 * @param status        Trạng thái giao dịch (SUCCESS hoặc FAILED)
 * @param message       Thông báo chi tiết phản hồi kết quả giao dịch
 * @param timestamp     Thời điểm thực hiện giao dịch
 */
public record TransferResponse(
        String transactionId,
        TransferStatus status,
        String message,
        LocalDateTime timestamp
) {

    /**
     * Constructor tiện ích với timestamp mặc định là thời gian hiện tại
     */
    public TransferResponse(String transactionId, TransferStatus status, String message) {
        this(transactionId, status, message, LocalDateTime.now());
    }

    /**
     * Factory method tạo phản hồi giao dịch thành công
     */
    public static TransferResponse success(String transactionId, String message) {
        return new TransferResponse(transactionId, TransferStatus.SUCCESS, message);
    }

    /**
     * Factory method tạo phản hồi giao dịch thất bại
     */
    public static TransferResponse failed(String transactionId, String message) {
        return new TransferResponse(transactionId, TransferStatus.FAILED, message);
    }
}
