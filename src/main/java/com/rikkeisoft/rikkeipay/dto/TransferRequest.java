package com.rikkeisoft.rikkeipay.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.rikkeisoft.rikkeipay.validation.ValidBankCode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Java Record đại diện cho yêu cầu chuyển khoản (TransferRequest) trong hệ sinh thái RikkeiPay.
 * DTO này đóng vai trò là giao diện dữ liệu đầu vào cho AI Agent Tool Calling và Core Banking Service.
 * Được tích hợp đầy đủ Jakarta Bean Validation và Jackson JsonPropertyDescription để cung cấp metadata cho LLM.
 *
 * @param senderAccountId       ID tài khoản nguồn của người dùng đang đăng nhập
 * @param receiverAccountNumber Số tài khoản người nhận (6 - 20 chữ số)
 * @param bankCode              Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG,...)
 * @param amount                Số tiền chuyển khoản (BigDecimal để bảo toàn độ chính xác tiền tệ, > 10,000 VND)
 * @param description           Nội dung chuyển khoản (tối đa 255 ký tự)
 */
public record TransferRequest(

        @JsonProperty(required = true)
        @JsonPropertyDescription("ID tài khoản nguồn của người dùng đang thực hiện giao dịch (VD: 'ACC-10029384')")
        @NotBlank(message = "ID tài khoản nguồn (senderAccountId) không được để trống")
        String senderAccountId,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Số tài khoản ngân hàng thụ hưởng của người nhận (gồm từ 6 đến 20 chữ số, VD: '19036789234012')")
        @NotBlank(message = "Số tài khoản người nhận (receiverAccountNumber) không được để trống")
        @Pattern(regexp = "^[0-9]{6,20}$", message = "Số tài khoản người nhận phải gồm từ 6 đến 20 chữ số")
        String receiverAccountNumber,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Mã ngân hàng thụ hưởng hợp lệ tại Việt Nam (VD: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB)")
        @NotBlank(message = "Mã ngân hàng nhận (bankCode) không được để trống")
        @ValidBankCode
        String bankCode,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Số tiền chuyển khoản tính bằng VND (bắt buộc phải lớn hơn 10,000 VND, tối thiểu từ 10,001 VND, VD: 500000)")
        @NotNull(message = "Số tiền chuyển khoản (amount) không được để trống")
        @DecimalMin(value = "10000.00", inclusive = false, message = "Số tiền chuyển khoản phải lớn hơn 10,000 VND (tối thiểu từ 10,001 VND)")
        @Digits(integer = 15, fraction = 2, message = "Số tiền không hợp lệ (tối đa 15 chữ số nguyên và 2 chữ số thập phân)")
        BigDecimal amount,

        @JsonPropertyDescription("Nội dung hoặc ghi chú chuyển khoản (tùy chọn, tối đa 255 ký tự, VD: 'Chuyen tien an trua')")
        @Size(max = 255, message = "Nội dung chuyển khoản (description) không được vượt quá 255 ký tự")
        String description

) {
    /**
     * Compact Constructor: Chuẩn hóa dữ liệu đầu vào (loại bỏ khoảng trắng thừa, viết hoa mã ngân hàng).
     */
    public TransferRequest {
        if (senderAccountId != null) {
            senderAccountId = senderAccountId.trim();
        }
        if (receiverAccountNumber != null) {
            receiverAccountNumber = receiverAccountNumber.trim();
        }
        if (bankCode != null) {
            bankCode = bankCode.trim().toUpperCase();
        }
        if (description != null) {
            description = description.trim();
        }
    }
}
