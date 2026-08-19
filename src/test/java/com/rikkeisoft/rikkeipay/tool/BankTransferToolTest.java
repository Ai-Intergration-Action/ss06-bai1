package com.rikkeisoft.rikkeipay.tool;

import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import com.rikkeisoft.rikkeipay.service.CoreBankingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.math.BigDecimal;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("Kiểm thử Spring AI Tool Bean (bankTransferTool) trong Spring Context")
class BankTransferToolTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private CoreBankingService coreBankingService;

    @Autowired
    private Function<TransferRequest, TransferResponse> bankTransferTool;

    @BeforeEach
    void setUp() {
        coreBankingService.initDefaultAccounts();
    }

    @Test
    @DisplayName("Kiểm tra Spring Context: Bean 'bankTransferTool' được khởi tạo và đăng ký thành công")
    void testBeanRegistrationInSpringContext() {
        assertThat(applicationContext.containsBean("bankTransferTool")).isTrue();
        assertThat(bankTransferTool).isNotNull();
    }

    @Test
    @DisplayName("Thực thi Tool: Đủ số dư -> Trừ tiền thành công và trả về trạng thái SUCCESS")
    void testBankTransferTool_Success_DeductsBalance() {
        String senderId = "ACC-10029384";
        BigDecimal initialBalance = coreBankingService.getBalance(senderId); // 50,000,000 VND
        BigDecimal transferAmount = new BigDecimal("5000000.00");

        TransferRequest request = new TransferRequest(
                senderId,
                "19036789234012",
                "MB",
                transferAmount,
                "Chuyen tien hoc phi"
        );

        TransferResponse response = bankTransferTool.apply(request);

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(TransferStatus.SUCCESS);
        assertThat(response.transactionId()).startsWith("TXN-");
        assertThat(response.message()).contains("thanh cong");

        // Kiểm tra số dư đã được trừ chính xác
        BigDecimal expectedBalance = initialBalance.subtract(transferAmount);
        assertThat(coreBankingService.getBalance(senderId)).isEqualByComparingTo(expectedBalance);
    }

    @Test
    @DisplayName("Thực thi Tool: Không đủ số dư -> Trả về FAILED và bảo toàn số dư tài khoản")
    void testBankTransferTool_InsufficientBalance_Fails() {
        String senderId = "ACC-10029384";
        BigDecimal initialBalance = coreBankingService.getBalance(senderId); // 50,000,000 VND
        BigDecimal transferAmount = new BigDecimal("999000000.00"); // 999 triệu VND

        TransferRequest request = new TransferRequest(
                senderId,
                "19036789234012",
                "TCB",
                transferAmount,
                "Chuyen tien vuot qua so du"
        );

        TransferResponse response = bankTransferTool.apply(request);

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(response.message()).contains("khong du de thuc hien giao dich");

        // Số dư không được thay đổi
        assertThat(coreBankingService.getBalance(senderId)).isEqualByComparingTo(initialBalance);
    }

    @Test
    @DisplayName("Thực thi Tool: Số tiền < 10,000 VND -> Bị chặn bởi Validation và trả về FAILED")
    void testBankTransferTool_InvalidAmount_FailsValidation() {
        String senderId = "ACC-10029384";
        BigDecimal initialBalance = coreBankingService.getBalance(senderId);

        TransferRequest request = new TransferRequest(
                senderId,
                "19036789234012",
                "VCB",
                new BigDecimal("5000.00"),
                "Chuyen 5k le"
        );

        TransferResponse response = bankTransferTool.apply(request);

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(response.message()).contains("Du lieu chuyen khoan khong hop le");
        assertThat(coreBankingService.getBalance(senderId)).isEqualByComparingTo(initialBalance);
    }

    @Test
    @DisplayName("Thực thi Tool: Tài khoản nguồn không tồn tại -> Trả về FAILED")
    void testBankTransferTool_NonExistentAccount_Fails() {
        TransferRequest request = new TransferRequest(
                "ACC-UNKNOWN-9999",
                "19036789234012",
                "MB",
                new BigDecimal("500000.00"),
                "Chuyen khoan tu tai khoan la"
        );

        TransferResponse response = bankTransferTool.apply(request);

        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(response.message()).contains("khong ton tai");
    }
}
