package com.rikkeisoft.rikkeipay.enums;

/**
 * Trạng thái kết quả xử lý giao dịch chuyển khoản trong hệ thống RikkeiPay Core Banking.
 */
public enum TransferStatus {
    /**
     * Giao dịch thành công
     */
    SUCCESS,

    /**
     * Giao dịch thất bại do vi phạm nghiệp vụ, hạn mức hoặc lỗi hệ thống
     */
    FAILED
}
