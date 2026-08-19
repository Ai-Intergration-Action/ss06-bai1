package com.rikkeisoft.rikkeipay.demo;

import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Lớp chạy mô phỏng kiểm thử cơ chế Validation trực tiếp trên console.
 * Chứng minh hệ thống RikkeiPay chặn đứng các TransferRequest không hợp lệ
 * và cho phép các giao dịch hợp lệ đi vào tầng Core Banking.
 */
public class TransferValidationDemo {

    private static final Validator validator;

    static {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    public static void main(String[] args) {
        printBanner();

        // Kịch bản 1: Số tiền <= 10,000 VND (Vi phạm @DecimalMin)
        System.out.println("================================================================================");
        System.out.println(" [TEST CASE 1] Số tiền chuyển khoản không hợp lệ (5,000 VND <= 10,000 VND)");
        System.out.println("================================================================================");
        TransferRequest request1 = new TransferRequest(
                "ACC-10029384",
                "0123456789",
                "VCB",
                new BigDecimal("5000"),
                "Chuyen tien tra tien cafe"
        );
        validateAndProcess(request1);

        // Kịch bản 2: Số tiền đúng bằng 10,000 VND (Biên - yêu cầu phải LỚN HƠN 10,000 VND)
        System.out.println("\n================================================================================");
        System.out.println(" [TEST CASE 2] Số tiền chuyển khoản đúng bằng 10,000 VND (Biên - không lớn hơn)");
        System.out.println("================================================================================");
        TransferRequest request2 = new TransferRequest(
                "ACC-10029384",
                "0123456789",
                "TCB",
                new BigDecimal("10000.00"),
                "Chuyen dung 10k"
        );
        validateAndProcess(request2);

        // Kịch bản 3: Số tài khoản người nhận bị trống hoặc chứa chữ cái
        System.out.println("\n================================================================================");
        System.out.println(" [TEST CASE 3] Số tài khoản người nhận để trống hoặc sai định dạng chữ số");
        System.out.println("================================================================================");
        TransferRequest request3 = new TransferRequest(
                "ACC-10029384",
                "   ",
                "MB",
                new BigDecimal("50000"),
                "Thanh toan tien an trua"
        );
        validateAndProcess(request3);

        // Kịch bản 4: Mã ngân hàng không nằm trong danh sách hỗ trợ
        System.out.println("\n================================================================================");
        System.out.println(" [TEST CASE 4] Mã ngân hàng nhận không hợp lệ (BANK_FAKE_XYZ)");
        System.out.println("================================================================================");
        TransferRequest request4 = new TransferRequest(
                "ACC-10029384",
                "19034567890123",
                "BANK_FAKE_XYZ",
                new BigDecimal("200000"),
                "Chuyen khoan lien ngan hang"
        );
        validateAndProcess(request4);

        // Kịch bản 5: Tổng hợp nhiều lỗi vi phạm đồng thời
        System.out.println("\n================================================================================");
        System.out.println(" [TEST CASE 5] Request vi phạm đồng thời nhiều ràng buộc");
        System.out.println("================================================================================");
        TransferRequest request5 = new TransferRequest(
                "",
                "ABC",
                "INVALID_BANK",
                new BigDecimal("-50000"),
                "A".repeat(300)
        );
        validateAndProcess(request5);

        // Kịch bản 6: Request hợp lệ hoàn chỉnh -> Giao dịch thành công
        System.out.println("\n================================================================================");
        System.out.println(" [TEST CASE 6] Request hợp lệ hoàn chỉnh -> Chuyển khoản thành công");
        System.out.println("================================================================================");
        TransferRequest request6 = new TransferRequest(
                "ACC-10029384",
                "19036789234012",
                "MB",
                new BigDecimal("1500000.00"),
                "Chuyen tien thue nha thang 8/2026"
        );
        validateAndProcess(request6);

        System.out.println("\n================================================================================");
        System.out.println(" [KET QUA] KET THUC KIEM TRA VALIDATION CHO RIKKEIPAY ASSISTANT SUITE");
        System.out.println("================================================================================");
    }

    /**
     * Hàm xử lý validate và in kết quả chi tiết
     */
    private static void validateAndProcess(TransferRequest request) {
        System.out.println(">> Input DTO: " + request);

        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);

        if (!violations.isEmpty()) {
            System.out.println(" [STATUS]: [X] VALIDATION FAILED! Phat hien " + violations.size() + " vi pham rang buoc:");
            int index = 1;
            for (ConstraintViolation<TransferRequest> violation : violations) {
                System.out.printf("   #%d. Thuoc tinh: [%s] | Gia tri sai: [%s] | Thong diep: %s%n",
                        index++,
                        violation.getPropertyPath(),
                        violation.getInvalidValue(),
                        violation.getMessage());
            }
            TransferResponse response = TransferResponse.failed(
                    "ERR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    "Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway."
            );
            System.out.println(">> Core Banking Response: " + response);
        } else {
            System.out.println(" [STATUS]: [V] VALIDATION PASSED! Du lieu hop le, tien hanh goi Core Banking...");
            String txId = "TXN-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            TransferResponse response = TransferResponse.success(
                    txId,
                    String.format("Chuyen thanh cong %,.2f VND den STK %s (%s).",
                            request.amount(), request.receiverAccountNumber(), request.bankCode())
            );
            System.out.println(">> Core Banking Response: " + response);
        }
    }

    private static void printBanner() {
        System.out.println("********************************************************************************");
        System.out.println("*            RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)          *");
        System.out.println("*          BAI 1: THIET KE DTO & RANG BUOC DU LIEU GIAO DICH CHUYEN KHOAN      *");
        System.out.println("********************************************************************************");
    }
}
