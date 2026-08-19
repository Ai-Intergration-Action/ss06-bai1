package com.rikkeisoft.rikkeipay.service;

import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dịch vụ giả lập hệ thống Core Banking của RikkeiPay.
 * Quản lý số dư tài khoản người dùng, sổ cái giao dịch và thực thi nghiệp vụ chuyển tiền an toàn.
 */
@Service
public class CoreBankingService {

    private static final Logger log = LoggerFactory.getLogger(CoreBankingService.class);
    private static final DateTimeFormatter TXN_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final Validator validator;

    // Bảng lưu trữ số dư tài khoản giả lập trong bộ nhớ (Thread-safe)
    private final Map<String, BigDecimal> accountLedger = new ConcurrentHashMap<>();

    public CoreBankingService(Validator validator) {
        this.validator = validator;
        initDefaultAccounts();
    }

    /**
     * Khởi tạo số dư tài khoản mặc định phục vụ kịch bản kiểm thử
     */
    public void initDefaultAccounts() {
        accountLedger.put("ACC-10029384", new BigDecimal("50000000.00")); // Tài khoản người dùng mẫu: 50 triệu VND
        accountLedger.put("ACC-0912345678", new BigDecimal("2000000.00"));  // Tài khoản phụ: 2 triệu VND
        accountLedger.put("ACC-DEFAULT", new BigDecimal("10000000.00"));    // Tài khoản tiêu chuẩn: 10 triệu VND
        log.info(">> [CoreBanking] Da khoi tao so du mac dinh cho {} tai khoan he thong.", accountLedger.size());
    }

    /**
     * Lấy số dư khả dụng hiện tại của một tài khoản
     */
    public BigDecimal getBalance(String accountId) {
        return accountLedger.get(accountId);
    }

    /**
     * Cập nhật số dư tài khoản (phục vụ test setup)
     */
    public void setBalance(String accountId, BigDecimal balance) {
        accountLedger.put(accountId, balance);
    }

    /**
     * Thực hiện nghiệp vụ chuyển khoản ngân hàng (Core Banking Transfer Engine)
     *
     * @param request DTO chứa thông tin chuyển khoản từ AI Agent Tool Calling
     * @return DTO TransferResponse chứa kết quả giao dịch và thông báo chi tiết
     */
    public TransferResponse executeTransfer(TransferRequest request) {
        log.info(">> [CoreBanking] Nhan yeu cau chuyen khoan: {}", request);

        // 1. Kiểm tra ràng buộc dữ liệu đầu vào (Validation)
        Set<ConstraintViolation<TransferRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            ConstraintViolation<TransferRequest> firstViolation = violations.iterator().next();
            String errorMsg = String.format("Du lieu chuyen khoan khong hop le: [%s] %s",
                    firstViolation.getPropertyPath(), firstViolation.getMessage());
            log.warn(">> [CoreBanking] Validation that bai: {}", errorMsg);
            return TransferResponse.failed(generateErrorTransactionId(), errorMsg);
        }

        String senderId = request.senderAccountId();
        BigDecimal transferAmount = request.amount();

        // 2. Kiểm tra sự tồn tại của tài khoản nguồn
        BigDecimal currentBalance = accountLedger.get(senderId);
        if (currentBalance == null) {
            String errorMsg = String.format("Giao dich that bai: Tai khoan nguon [%s] khong ton tai trong he thong RikkeiPay.", senderId);
            log.error(">> [CoreBanking] {}", errorMsg);
            return TransferResponse.failed(generateErrorTransactionId(), errorMsg);
        }

        // 3. Kiểm tra số dư tài khoản nguồn
        if (currentBalance.compareTo(transferAmount) < 0) {
            String errorMsg = String.format("Giao dich that bai: So du tai khoan [%s] khong du de thuc hien giao dich. " +
                            "So du kha dung: %,.2f VND | So tien yeu cau chuyen: %,.2f VND.",
                    senderId, currentBalance, transferAmount);
            log.warn(">> [CoreBanking] {}", errorMsg);
            return TransferResponse.failed(generateTransactionId(), errorMsg);
        }

        // 4. Trừ tiền tài khoản nguồn (Atomic update)
        BigDecimal newBalance = currentBalance.subtract(transferAmount);
        accountLedger.put(senderId, newBalance);

        // 5. Tạo mã giao dịch duy nhất và phản hồi thành công
        String transactionId = generateTransactionId();
        String successMsg = String.format("Chuyen khoan thanh cong %,.2f VND den STK %s (%s). Noi dung: '%s'. So du con lai: %,.2f VND.",
                transferAmount,
                request.receiverAccountNumber(),
                request.bankCode(),
                (request.description() != null && !request.description().isBlank()) ? request.description() : "Chuyen tien RikkeiPay",
                newBalance);

        log.info(">> [CoreBanking] [THANH CONG] Ma GD: {} | So du moi cua [{}]: %,.2f VND", transactionId, senderId, newBalance);
        return TransferResponse.success(transactionId, successMsg);
    }

    private String generateTransactionId() {
        return "TXN-" + LocalDateTime.now().format(TXN_DATE_FORMAT) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String generateErrorTransactionId() {
        return "ERR-" + LocalDateTime.now().format(TXN_DATE_FORMAT) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
