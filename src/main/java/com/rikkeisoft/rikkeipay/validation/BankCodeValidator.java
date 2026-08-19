package com.rikkeisoft.rikkeipay.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Set;

/**
 * Validator triển khai logic kiểm tra tính hợp lệ của mã ngân hàng nhận trong TransferRequest.
 */
public class BankCodeValidator implements ConstraintValidator<ValidBankCode, String> {

    /**
     * Danh sách các mã ngân hàng hợp lệ tại Việt Nam được hệ thống RikkeiPay chấp nhận
     */
    public static final Set<String> SUPPORTED_BANKS = Set.of(
            "VCB",   // Vietcombank
            "TCB",   // Techcombank
            "MB",    // MBBank
            "BIDV",  // BIDV
            "CTG",   // VietinBank
            "ACB",   // Á Châu Bank
            "VPB",   // VPBank
            "TPB",   // TPBank
            "STB",   // Sacombank
            "HDB",   // HDBank
            "OCB",   // Phương Đông
            "SHB",   // Sài Gòn - Hà Nội
            "MSB",   // Hàng Hải
            "VIB",   // Quốc Tế
            "AGR",   // Agribank
            "LPB"    // LPBank
    );

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.trim().isEmpty()) {
            // Null hoặc rỗng sẽ được xử lý bởi @NotBlank
            return true;
        }
        return SUPPORTED_BANKS.contains(value.trim().toUpperCase());
    }
}
