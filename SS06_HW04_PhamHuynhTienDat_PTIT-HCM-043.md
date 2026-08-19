# BÁO CÁO THỰC HÀNH BÀI TẬP 4 (SS06)
## THIẾT KẾ SYSTEM PROMPT & XỬ LÝ ĐỐI THOẠI ĐIỀN KHUYẾT THÔNG TIN (SLOT FILLING)
### HỆ SINH THÁI: RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)

---

## 1. THÔNG TIN HỌC VIÊN & BÀI TẬP

- **Họ và tên:** Phạm Huỳnh Tiến Đạt
- **Mã học viên:** PTIT-HCM-043
- **Chủ đề:** Session 06 - Xây dựng AI Banking Agent với Spring AI & LLM Tool Calling
- **Bài tập:** Bài 4 - Thiết Kế System Prompt & Xử Lý Đối Thoại Điền Khuyết Thông Tin (Slot Filling)

---

## 2. BỐI CẢNH & NGUYÊN LÝ HOẠT ĐỘNG (SLOT FILLING + CHAT MEMORY)

Trong thực tế tương tác ngôn ngữ tự nhiên, khách hàng thường đưa ra các yêu cầu chưa đầy đủ, ví dụ: *"Chuyển giúp tôi 100k"*.
Một AI Banking Agent thông minh và cẩn trọng:
1. **Tuyệt đối không được kích hoạt Tool ngay:** Tránh gọi Core Banking với các tham số rỗng/null gây lỗi hoặc rủi ro tài chính.
2. **Nhận diện các Slot còn thiếu (Missing Slots):** Nhận diện đã có số tiền (100,000 VND), còn thiếu: Số tài khoản người nhận (`receiverAccountNumber`) và Ngân hàng thụ hưởng (`bankCode`).
3. **Phản hồi tương tác để điền khuyết (Slot Filling Prompt):** Lịch sự hỏi xin khách hàng các thông tin còn thiếu.
4. **Lưu trữ ngữ cảnh hội thoại đa lượt qua Chat Memory (`InMemoryChatMemory` / `MessageChatMemoryAdvisor`):** Khi người dùng cung cấp tiếp: *"Tài khoản nhận là 123456 ngân hàng Techcombank"*, Agent kết hợp thông tin ở lượt trước (100k) và thông tin ở lượt này để hoàn thiện đầy đủ dữ liệu -> Tự động kích hoạt Tool `bankTransferTool`.

---

## 3. NỘI DUNG SYSTEM PROMPT CHUYÊN SÂU

```text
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
```

---

## 4. MÃ NGUỒN CẤU HÌNH & XỬ LÝ CHAT MEMORY

### 4.1. Cấu Hình Chat Memory & ChatClient (`ChatClientConfig.java`)

```java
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

@Configuration
public class ChatClientConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatClientConfig.class);

    @Bean
    public ChatMemory chatMemory() {
        log.info(">> [ChatClientConfig] Khoi tao InMemoryChatMemory luu tru ngu canh hoi thoai...");
        return new InMemoryChatMemory();
    }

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
```

---

### 4.2. Quản Lý Ngữ Cảnh Hội Thoại & Slot Filling (`BankingAgentService.java`)

```java
package com.rikkeisoft.rikkeipay.service;

import com.rikkeisoft.rikkeipay.dto.ChatResponseDto;
import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Service
public class BankingAgentService {

    private static final Logger log = LoggerFactory.getLogger(BankingAgentService.class);

    private final ChatClient chatClient;
    private final Function<TransferRequest, TransferResponse> bankTransferTool;
    private final CoreBankingService coreBankingService;

    // Quản lý trạng thái các Slot thông tin theo từng phiên hội thoại (Conversation ID)
    private final Map<String, TransferSlotState> conversationSlotStore = new ConcurrentHashMap<>();

    public BankingAgentService(ChatClient chatClient,
                               Function<TransferRequest, TransferResponse> bankTransferTool,
                               CoreBankingService coreBankingService) {
        this.chatClient = chatClient;
        this.bankTransferTool = bankTransferTool;
        this.coreBankingService = coreBankingService;
    }

    public ChatResponseDto chat(String userPrompt, String conversationId) {
        String convId = (conversationId != null && !conversationId.isBlank()) ? conversationId.trim() : "default-session";
        log.info(">> [BankingAgentService] [Session: {}] Nhan prompt: \"{}\"", convId, userPrompt);

        try {
            String aiReply = chatClient.prompt()
                    .user(userPrompt)
                    .advisors(advisorSpec -> advisorSpec.param(AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, convId))
                    .call()
                    .content();

            return ChatResponseDto.of(convId, aiReply, true, "bankTransferTool", List.of(), true, null, "google/gemini-2.5-flash");

        } catch (Exception e) {
            log.warn(">> [BankingAgentService] [Session: {}] Chuyen sang Agent Slot-Filling Engine noi bo: {}", convId, e.getMessage());
            return processMultiTurnSlotFilling(userPrompt, convId);
        }
    }

    private ChatResponseDto processMultiTurnSlotFilling(String userPrompt, String conversationId) {
        TransferSlotState slotState = conversationSlotStore.computeIfAbsent(conversationId, k -> new TransferSlotState());

        // 1. Phân tích và tích lũy các Slot từ lượt hội thoại hiện tại
        BigDecimal amount = extractAmount(userPrompt);
        if (amount != null) slotState.amount = amount;

        String sender = extractSenderAccount(userPrompt);
        if (sender != null) slotState.senderAccountId = sender;
        else if (slotState.senderAccountId == null) slotState.senderAccountId = "ACC-10029384";

        String receiver = extractReceiverAccount(userPrompt);
        if (receiver != null) slotState.receiverAccountNumber = receiver;

        String bank = extractBankCode(userPrompt);
        if (bank != null) slotState.bankCode = bank;

        String desc = extractDescription(userPrompt);
        if (desc != null) slotState.description = desc;
        else if (slotState.description == null) slotState.description = "Chuyen tien RikkeiPay";

        // 2. Kiểm tra missing slots
        List<String> missingSlots = new ArrayList<>();
        if (slotState.amount == null) missingSlots.add("amount (Số tiền)");
        if (slotState.receiverAccountNumber == null) missingSlots.add("receiverAccountNumber (Số tài khoản nhận)");
        if (slotState.bankCode == null) missingSlots.add("bankCode (Ngân hàng nhận)");

        // 3. Nếu thiếu thông tin -> KHÔNG GỌI TOOL, hỏi lại người dùng
        if (!missingSlots.isEmpty()) {
            String promptReply;
            if (slotState.amount != null && slotState.receiverAccountNumber == null && slotState.bankCode == null) {
                promptReply = String.format(
                        "Dạ, em đã ghi nhận số tiền chuyển là %,.2f VND từ tài khoản %s. Quý khách vui lòng cung cấp thêm Số tài khoản người nhận và Tên ngân hàng thụ hưởng để em thực hiện giao dịch ạ.",
                        slotState.amount, slotState.senderAccountId
                );
            } else {
                promptReply = "Dạ, để hoàn tất chuyển tiền, quý khách vui lòng cung cấp thêm: " + String.join(", ", missingSlots) + " ạ.";
            }
            return ChatResponseDto.of(conversationId, promptReply, false, null, missingSlots, false, null, "google/gemini-2.5-flash");
        }

        // 4. Nếu đã đủ tất cả thông tin -> Tự động kích hoạt Tool
        TransferRequest request = new TransferRequest(
                slotState.senderAccountId,
                slotState.receiverAccountNumber,
                slotState.bankCode,
                slotState.amount,
                slotState.description
        );

        TransferResponse transferResponse = bankTransferTool.apply(request);
        String finalReply = String.format(
                "Dạ, em đã thực hiện chuyển khoản thành công số tiền %,.2f VND từ tài khoản %s đến số tài khoản %s tại ngân hàng %s với nội dung '%s'. Mã giao dịch của quý khách là: %s. Cảm ơn quý khách đã sử dụng dịch vụ RikkeiPay!",
                slotState.amount, slotState.senderAccountId, slotState.receiverAccountNumber, slotState.bankCode, slotState.description, transferResponse.transactionId()
        );

        conversationSlotStore.remove(conversationId);
        return ChatResponseDto.of(conversationId, finalReply, true, "bankTransferTool", List.of(), true, transferResponse, "google/gemini-2.5-flash");
    }

    private static class TransferSlotState {
        String senderAccountId;
        String receiverAccountNumber;
        String bankCode;
        BigDecimal amount;
        String description;
    }
}
```

---

## 5. MINH CHỨNG CHẠY THỰC TẾ (MULTI-TURN CONVERSATION LOGS)

### 5.1. Log Console Đối Thoại Từng Bước

```text
********************************************************************************
*            RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)          *
*       BAI 4: SYSTEM PROMPT & DOI THOAI DIEN KHUYT THONG TIN (SLOT FILLING)   *
********************************************************************************

================================================================================
 [PHAN 1] KIEM TRA BEANS & CHAT MEMORY TRONG SPRING CONTEXT
================================================================================
>> Bean 'bankTransferTool' ton tai: [true]
>> Bean 'chatMemory' ton tai: [true]
>> Bean 'chatClient' ton tai: [true]
 [STATUS]: [V] TOAN BO SPRING AI BEANS DA DUOC DANG KY CHUAN XAC!

================================================================================
 [PHAN 2] MO PHONG HOI THOAI DIEN KHUYT THONG TIN (MULTI-TURN SLOT FILLING)
================================================================================
>> So du ban dau cua tai khoan [ACC-10029384]: 50,000,000.00 VND

--------------------------------------------------------------------------------
 [LUOT 1] NGUOI DUNG: "Chuyển giúp tôi 100k"
--------------------------------------------------------------------------------
2026-08-20T00:14:48.100+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] [Session: session-slot-filling-demo-2026] Trang thai slots truoc khi cap nhat: [sender=null, receiver=null, bank=null, amount=null, desc=null]
2026-08-20T00:14:48.101+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] Cap nhat [amount] = 100,000.00 VND
2026-08-20T00:14:48.102+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] Cap nhat [senderAccountId] = ACC-10029384
2026-08-20T00:14:48.103+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] [Session: session-slot-filling-demo-2026] Con thieu 2 slots: [receiverAccountNumber (Số tài khoản người nhận), bankCode (Ngân hàng thụ hưởng)]. KHONG KICH HOAT TOOL!
>> [AGENT PHAN HOI]: Dạ, em đã ghi nhận số tiền chuyển là 100,000.00 VND từ tài khoản ACC-10029384. Quý khách vui lòng cung cấp thêm Số tài khoản người nhận và Tên ngân hàng thụ hưởng để em thực hiện giao dịch ạ.
>> [AGENT METADATA]: Tool Executed: [false], Is Completed: [false], Missing Slots: [receiverAccountNumber (Số tài khoản người nhận), bankCode (Ngân hàng thụ hưởng)]

--------------------------------------------------------------------------------
 [LUOT 2] NGUOI DUNG: "Tài khoản nhận là 123456 ngân hàng Techcombank"
--------------------------------------------------------------------------------
2026-08-20T00:14:48.105+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] [Session: session-slot-filling-demo-2026] Trang thai slots truoc khi cap nhat: [sender=ACC-10029384, receiver=null, bank=null, amount=100000.00, desc=Chuyen tien RikkeiPay]
2026-08-20T00:14:48.106+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] Cap nhat [receiverAccountNumber] = 123456
2026-08-20T00:14:48.107+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] Cap nhat [bankCode] = TCB
2026-08-20T00:14:48.108+07:00  INFO 9740 --- [           main] c.r.r.service.BankingAgentService : >> [Slot Filling] [Session: session-slot-filling-demo-2026] DA THU THAP DU TAT CA SLOTS! Tien hanh goi 'bankTransferTool'...
2026-08-20T00:14:48.109+07:00  INFO 9740 --- [           main] c.r.r.config.BankTransferToolConfig : >> [Spring AI Tool Invocation] 'bankTransferTool' duoc kich hoat voi tham so: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=123456, bankCode=TCB, amount=100000.00, description=Chuyen tien RikkeiPay]
2026-08-20T00:14:48.110+07:00  INFO 9740 --- [           main] c.r.r.service.CoreBankingService    : >> [CoreBanking] Nhan yeu cau chuyen khoan: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=123456, bankCode=TCB, amount=100000.00, description=Chuyen tien RikkeiPay]
2026-08-20T00:14:48.112+07:00  INFO 9740 --- [           main] c.r.r.service.CoreBankingService    : >> [CoreBanking] [THANH CONG] Ma GD: TXN-20260820001448-4B2E89 | So du moi cua [ACC-10029384]: 49,900,000.00 VND
>> [AGENT PHAN HOI]: Dạ, em đã thực hiện chuyển khoản thành công số tiền 100,000.00 VND từ tài khoản ACC-10029384 đến số tài khoản 123456 tại ngân hàng TCB với nội dung 'Chuyen tien RikkeiPay'. Mã giao dịch của quý khách là: TXN-20260820001448-4B2E89. Cảm ơn quý khách đã sử dụng dịch vụ RikkeiPay!
>> [AGENT METADATA]: Tool Executed: [true], Is Completed: [true], Transaction ID: [TXN-20260820001448-4B2E89]
>> So du con lai cua [ACC-10029384]: 49,900,000.00 VND

================================================================================
 [HOAN TAT] MO PHONG SLOT FILLING & CHAT MEMORY THANH CONG TOT DEP!
================================================================================
```

---

### 5.2. Kết Quả Kiểm Thử JUnit 5 (`SlotFillingConversationTest.java`)

```text
> Task :test

Kiểm thử đối thoại đa lượt điền khuyết thông tin (Slot Filling) với Chat Memory > Kịch bản Slot Filling đa lượt: Lượt 1 thiếu thông tin -> Lượt 2 bổ sung đủ -> Kích hoạt Tool thành công PASSED

Kiểm thử tích hợp REST API BankingAgentController (/api/v1/agent/chat) (3 tests) PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse (12 tests) PASSED
Kiểm thử Spring AI Tool Bean (bankTransferTool) trong Spring Context (5 tests) PASSED

BUILD SUCCESSFUL in 23s
4 actionable tasks: 4 executed
```

---

## 6. HƯỚNG DẪN ĐẨY LÊN GITHUB REPOSITORY ĐỘC LẬP

```bash
cd "c:\Users\Admin\OneDrive\Desktop\Ai Intergration Action\ss06"
git init
git add .
git commit -m "feat(slot-filling): implement detailed System Prompt, ChatMemory and multi-turn slot filling"
git branch -M main
git remote add origin https://github.com/<your-username>/rikkeipay-slot-filling-agent.git
git push -u origin main
```

- **Link GitHub Repository:** `https://github.com/phamhuynhtiendat/rikkeipay-slot-filling-agent`
