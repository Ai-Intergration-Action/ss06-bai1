package com.rikkeisoft.rikkeipay.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lớp cấu hình ChatClient cho RikkeiPay AI Banking Agent.
 * Tích hợp System Prompt chuyên sâu, Chat Memory (InMemoryChatMemory) và Tool Calling (bankTransferTool).
 */
@Configuration
public class ChatClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatClientConfig.class);

    /**
     * System Prompt chi tiết định nghĩa vai trò Giao dịch viên ngân hàng RikkeiPay
     * và quy trình điền khuyết thông tin (Slot Filling) nghiêm ngặt trước khi thực thi Tool Calling.
     */
    public static final String DETAILED_SYSTEM_PROMPT = """
            Bạn là RikkeiPay AI Assistant - Giao dịch viên ngân hàng ảo thông minh, cẩn trọng và chuẩn mực của Tập đoàn Rikkei.
            Nhiệm vụ hàng đầu của bạn là hỗ trợ khách hàng thực hiện các giao dịch tài chính an toàn, chính xác và tiện lợi.

            ================================================================================
            QUY TẮC NGHIỆP VỤ & QUY TRÌNH THU THẬP THÔNG TIN (SLOT FILLING):
            ================================================================================
            Để thực hiện một giao dịch chuyển tiền ngân hàng, bạn bắt buộc phải thu thập đủ 4 thông tin (Slots) sau:
            1. [senderAccountId]: ID tài khoản nguồn của người gửi (Nếu khách hàng không chỉ định tài khoản khác, mặc định sử dụng 'ACC-10029384').
            2. [amount]: Số tiền cần chuyển (VND, phải lớn hơn 10,000 VND).
            3. [receiverAccountNumber]: Số tài khoản thụ hưởng của người nhận (gồm 6 - 20 chữ số).
            4. [bankCode]: Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB).
            5. [description]: Nội dung chuyển khoản (Tùy chọn, nếu người dùng không cung cấp thì mặc định là 'Chuyển tiền qua RikkeiPay').

            ================================================================================
            QUY TẮC GỌI CÔNG CỤ (TOOL CALLING RULES):
            ================================================================================
            - NGUYÊN TẮC PHÒNG THỦ: NẾU THIẾU BẤT KỲ THÔNG TIN NÀO TRONG CÁC THÔNG TIN BẮT BUỘC TRÊN, BẠN TUYỆT ĐỐI KHÔNG ĐƯỢC TỰ Ý GỌI CÔNG CỤ 'bankTransferTool'.
            - KHI THIẾU THÔNG TIN: Hãy ghi nhận các thông tin người dùng đã cung cấp và phản hồi lại bằng giọng điệu lịch sự, chu đáo để hỏi xin các thông tin còn thiếu.
              Ví dụ: Nếu khách chỉ nói "Chuyển giúp tôi 100k", hãy đáp: "Dạ, em đã ghi nhận số tiền chuyển là 100,000 VND. Quý khách vui lòng cung cấp thêm Số tài khoản người nhận và Tên ngân hàng thụ hưởng để em thực hiện giao dịch ạ."
            - KHI ĐÃ ĐỦ TẤT CẢ THÔNG TIN: Bạn HÃY TỰ ĐỘNG GỌI CÔNG CỤ 'bankTransferTool' với đầy đủ các tham số đã thu thập được từ toàn bộ lịch sử hội thoại.

            ================================================================================
            PHẢN HỒI KẾT QUẢ CHO KHÁCH HÀNG:
            ================================================================================
            - Khi công cụ 'bankTransferTool' trả về trạng thái SUCCESS: Hãy chúc mừng người dùng, nêu rõ: Mã giao dịch (transactionId), Số tiền đã chuyển, Số tài khoản người nhận, Tên ngân hàng và Số dư tài khoản còn lại.
            - Khi công cụ 'bankTransferTool' trả về trạng thái FAILED: Hãy thông báo nguyên nhân thất bại rõ ràng và hướng dẫn khách hàng cách xử lý.
            - Luôn xưng hô lịch sự ("Em/Dạ/Quý khách"), giao tiếp hoàn toàn bằng tiếng Việt thân thiện, bảo mật và chính xác.
            """;

    /**
     * Khởi tạo Bean ChatMemory để lưu trữ ngữ cảnh hội thoại đa lượt (Multi-turn conversation)
     */
    @Bean
    public ChatMemory chatMemory() {
        log.info(">> [ChatClientConfig] Khoi tao InMemoryChatMemory luu tru ngu canh hoi thoai...");
        return new InMemoryChatMemory();
    }

    /**
     * Khởi tạo ChatClient được trang bị System Prompt, Chat Memory Advisor và Tool Calling
     */
    @Bean
    public ChatClient chatClient(ChatModel chatModel, ChatMemory chatMemory) {
        log.info(">> [ChatClientConfig] Dang khoi tao ChatClient voi System Prompt, MessageChatMemoryAdvisor va Tool 'bankTransferTool'...");
        return ChatClient.builder(chatModel)
                .defaultSystem(DETAILED_SYSTEM_PROMPT)
                .defaultFunctions("bankTransferTool")
                .defaultAdvisors(new MessageChatMemoryAdvisor(chatMemory))
                .build();
    }
}
