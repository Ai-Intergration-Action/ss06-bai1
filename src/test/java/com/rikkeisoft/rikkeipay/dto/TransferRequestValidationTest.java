package com.rikkeisoft.rikkeipay.dto;

import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse")
class TransferRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("Giao dịch hợp lệ: Mọi trường thông tin hợp lệ -> Không có lỗi vi phạm nào")
    void testValidTransferRequest_ShouldPass() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "VCB",
                new BigDecimal("500000.00"),
                "Chuyen tien hoc phi thang 8"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Ràng buộc số tiền: Số tiền < 10,000 VND -> Bị chặn với lỗi @DecimalMin")
    void testAmountLessThan10000Vnd_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "TCB",
                new BigDecimal("5000"),
                "Chuyen tien cafe"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("amount") &&
                v.getMessage().contains("lớn hơn 10,000 VND")
        );
    }

    @Test
    @DisplayName("Ràng buộc số tiền: Số tiền chính xác bằng 10,000 VND (Biên) -> Bị chặn vì yêu cầu > 10,000")
    void testAmountExact10000Vnd_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "MB",
                new BigDecimal("10000.00"),
                "Chuyen dung 10,000"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("amount"));
    }

    @Test
    @DisplayName("Ràng buộc số tiền: Số tiền tối thiểu 10,001 VND -> Hợp lệ")
    void testAmount10001Vnd_ShouldPass() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "MB",
                new BigDecimal("10001.00"),
                "Chuyen 10,001 VND"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Ràng buộc số tiền: Số tiền null -> Bị chặn bởi @NotNull")
    void testAmountNull_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "MB",
                null,
                "Chuyen tien null"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("amount") &&
                v.getMessage().contains("không được để trống")
        );
    }

    @Test
    @DisplayName("Ràng buộc STK người nhận: Bị để trống hoặc toàn khoảng trắng -> Bị chặn bởi @NotBlank")
    void testReceiverAccountNumberBlank_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "   ",
                "BIDV",
                new BigDecimal("50000"),
                "Chuyen khoan"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("receiverAccountNumber"));
    }

    @Test
    @DisplayName("Ràng buộc STK người nhận: Chứa ký tự chữ cái hoặc độ dài < 6 -> Bị chặn bởi @Pattern")
    void testReceiverAccountNumberInvalidFormat_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "ACC1234",
                "BIDV",
                new BigDecimal("50000"),
                "Chuyen khoan"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("receiverAccountNumber") &&
                v.getMessage().contains("chữ số")
        );
    }

    @Test
    @DisplayName("Ràng buộc mã ngân hàng: Mã không thuộc danh sách ngân hàng hỗ trợ -> Bị chặn bởi @ValidBankCode")
    void testInvalidBankCode_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "UNKNOWN_BANK",
                new BigDecimal("50000"),
                "Chuyen khoan"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("bankCode") &&
                v.getMessage().contains("không nằm trong danh sách hợp lệ")
        );
    }

    @Test
    @DisplayName("Ràng buộc mã ngân hàng: Hỗ trợ mã ngân hàng chữ thường và tự động chuẩn hóa viết hoa")
    void testBankCode_LowercaseNormalized_ShouldPass() {
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "vcb",
                new BigDecimal("50000"),
                "Chuyen khoan"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isEmpty();
        assertThat(request.bankCode()).isEqualTo("VCB");
    }

    @Test
    @DisplayName("Ràng buộc tài khoản nguồn: Bị trống -> Bị chặn bởi @NotBlank")
    void testSenderAccountIdBlank_ShouldFail() {
        TransferRequest request = new TransferRequest(
                "",
                "19034567891234",
                "VCB",
                new BigDecimal("50000"),
                "Chuyen khoan"
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getPropertyPath().toString().equals("senderAccountId"));
    }

    @Test
    @DisplayName("Ràng buộc nội dung: Vượt quá 255 ký tự -> Bị chặn bởi @Size")
    void testDescriptionExceedsMaxLength_ShouldFail() {
        String longDescription = "A".repeat(256);
        TransferRequest request = new TransferRequest(
                "ACC_0912345678",
                "19034567891234",
                "VCB",
                new BigDecimal("50000"),
                longDescription
        );

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("description") &&
                v.getMessage().contains("không được vượt quá 255 ký tự")
        );
    }

    @Test
    @DisplayName("Kiểm thử TransferResponse: Factory methods tạo response SUCCESS và FAILED chính xác")
    void testTransferResponse_FactoryMethods() {
        TransferResponse successResp = TransferResponse.success("TXN-123456", "Giao dich thanh cong");
        assertThat(successResp.transactionId()).isEqualTo("TXN-123456");
        assertThat(successResp.status()).isEqualTo(TransferStatus.SUCCESS);
        assertThat(successResp.message()).isEqualTo("Giao dich thanh cong");
        assertThat(successResp.timestamp()).isNotNull();

        TransferResponse failedResp = TransferResponse.failed("TXN-ERR-999", "So du khong du");
        assertThat(failedResp.transactionId()).isEqualTo("TXN-ERR-999");
        assertThat(failedResp.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(failedResp.message()).isEqualTo("So du khong du");
        assertThat(failedResp.timestamp()).isNotNull();
    }
}
