package com.rikkeisoft.rikkeipay.config;

import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.service.CoreBankingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.function.Function;

/**
 * Lớp cấu hình khai báo và đăng ký Spring AI Tool Bean (Function Bean).
 * Cho phép Spring AI tự động trích xuất metadata và đăng ký công cụ ngân hàng vào LLM Tool Registry.
 */
@Configuration
public class BankTransferToolConfig {

    private static final Logger log = LoggerFactory.getLogger(BankTransferToolConfig.class);

    /**
     * Khai báo Java Bean thực thi interface java.util.function.Function<TransferRequest, TransferResponse>.
     *
     * Annotation @Description cung cấp metadata chi tiết để mô hình ngôn ngữ (LLM - ví dụ: Gemini / OpenAI)
     * hiểu rõ mục đích của công cụ và kích hoạt đúng thời điểm thông qua cơ chế Function Calling.
     *
     * @param coreBankingService Dịch vụ Core Banking xử lý kiểm tra số dư và trừ tiền
     * @return Hàm Function tiếp nhận TransferRequest và trả về TransferResponse
     */
    @Bean(name = "bankTransferTool")
    @Description("""
            Thực hiện giao dịch chuyển khoản ngân hàng trong hệ sinh thái RikkeiPay Core Banking.
            Công cụ này xử lý chuyển tiền giữa tài khoản nguồn của người dùng đăng nhập đến số tài khoản thụ hưởng tại bất kỳ ngân hàng nào được hỗ trợ tại Việt Nam (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB).
            Yêu cầu đầu vào bắt buộc:
            - senderAccountId: ID tài khoản nguồn của người dùng đang đăng nhập (VD: 'ACC-10029384')
            - receiverAccountNumber: Số tài khoản thụ hưởng người nhận (6 - 20 chữ số)
            - bankCode: Mã ngân hàng nhận viết tắt (VD: 'VCB', 'TCB', 'MB')
            - amount: Số tiền chuyển khoản (VND), phải lớn hơn 10,000 VND
            - description: Nội dung chuyển khoản (tùy chọn)
            Kết quả trả về gồm mã giao dịch duy nhất (transactionId), trạng thái (SUCCESS/FAILED) và thông báo chi tiết số dư.
            """)
    public Function<TransferRequest, TransferResponse> bankTransferTool(CoreBankingService coreBankingService) {
        log.info(">> [Spring AI Tool Registry] Dang dang ky Bean Function: 'bankTransferTool' (Function<TransferRequest, TransferResponse>)...");
        return request -> {
            log.info(">> [Spring AI Tool Invocation] 'bankTransferTool' duoc kich hoat voi tham so: {}", request);
            return coreBankingService.executeTransfer(request);
        };
    }
}
