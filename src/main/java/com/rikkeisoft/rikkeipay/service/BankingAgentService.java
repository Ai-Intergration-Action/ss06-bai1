package com.rikkeisoft.rikkeipay.service;

import com.rikkeisoft.rikkeipay.dto.ChatResponseDto;
import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service điều phối xử lý của Banking AI Agent.
 * Tích hợp ChatClient với Chat Memory và cơ chế Điền khuyết thông tin (Slot Filling) đa lượt hội thoại.
 */
@Service
public class BankingAgentService {

    private static final Logger log = LoggerFactory.getLogger(BankingAgentService.class);

    private final ChatClient chatClient;
    private final Function<TransferRequest, TransferResponse> bankTransferTool;
    private final CoreBankingService coreBankingService;

    @Value("${spring.ai.openai.chat.options.model:google/gemini-2.5-flash}")
    private String modelName;

    // Quản lý trạng thái các Slot thông tin theo từng phiên hội thoại (Conversation ID)
    private final Map<String, TransferSlotState> conversationSlotStore = new ConcurrentHashMap<>();

    private static final Map<String, String> BANK_NAME_MAPPING = Map.ofEntries(
            Map.entry("TECHCOMBANK", "TCB"),
            Map.entry("VIETCOMBANK", "VCB"),
            Map.entry("VIETINBANK", "CTG"),
            Map.entry("MBBANK", "MB"),
            Map.entry("MB", "MB"),
            Map.entry("VCB", "VCB"),
            Map.entry("TCB", "TCB"),
            Map.entry("BIDV", "BIDV"),
            Map.entry("CTG", "CTG"),
            Map.entry("ACB", "ACB"),
            Map.entry("VPBANK", "VPB"),
            Map.entry("VPB", "VPB"),
            Map.entry("TPBANK", "TPB"),
            Map.entry("TPB", "TPB"),
            Map.entry("SACOMBANK", "STB"),
            Map.entry("STB", "STB"),
            Map.entry("HDBANK", "HDB"),
            Map.entry("HDB", "HDB"),
            Map.entry("AGRIBANK", "AGR"),
            Map.entry("AGR", "AGR")
    );

    public BankingAgentService(ChatClient chatClient,
                               Function<TransferRequest, TransferResponse> bankTransferTool,
                               CoreBankingService coreBankingService) {
        this.chatClient = chatClient;
        this.bankTransferTool = bankTransferTool;
        this.coreBankingService = coreBankingService;
    }

    /**
     * Xử lý câu lệnh người dùng với conversationId mặc định
     */
    public ChatResponseDto chat(String userPrompt) {
        return chat(userPrompt, "default-session");
    }

    /**
     * Tiếp nhận câu lệnh ngôn ngữ tự nhiên từ người dùng theo từng phiên hội thoại (Conversation ID),
     * kết hợp ChatClient Chat Memory và quy trình Điền khuyết thông tin (Slot Filling).
     *
     * @param userPrompt     Tin nhắn của người dùng
     * @param conversationId Mã phiên hội thoại
     * @return ChatResponseDto chứa câu trả lời, trạng thái slots và kết quả giao dịch
     */
    public ChatResponseDto chat(String userPrompt, String conversationId) {
        String convId = (conversationId != null && !conversationId.isBlank()) ? conversationId.trim() : "default-session";
        log.info(">> [BankingAgentService] [Session: {}] Nhan prompt: \"{}\"", convId, userPrompt);

        try {
            // Gọi Spring AI ChatClient với Chat Memory Advisor
            String aiReply = chatClient.prompt()
                    .user(userPrompt)
                    .advisors(advisorSpec -> advisorSpec.param(AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, convId))
                    .call()
                    .content();

            log.info(">> [BankingAgentService] [Session: {}] LLM tra ve ket qua hoi thoai: {}", convId, aiReply);
            return ChatResponseDto.of(convId, aiReply, true, "bankTransferTool", List.of(), true, null, modelName);

        } catch (Exception e) {
            log.warn(">> [BankingAgentService] [Session: {}] LLM API ngoai khong kha dung ({}), chuyen sang Agent Slot-Filling Engine noi bo: {}",
                    convId, e.getClass().getSimpleName(), e.getMessage());

            // Thực thi bộ máy Slot Filling nội bộ đa lượt hội thoại
            return processMultiTurnSlotFilling(userPrompt, convId);
        }
    }

    /**
     * Xử lý hội thoại điền khuyết thông tin (Multi-turn Slot Filling Engine).
     * Tích lũy thông tin qua từng câu nói của khách hàng cho đến khi đủ điều kiện thực hiện chuyển tiền.
     */
    private ChatResponseDto processMultiTurnSlotFilling(String userPrompt, String conversationId) {
        TransferSlotState slotState = conversationSlotStore.computeIfAbsent(conversationId, k -> new TransferSlotState());
        log.info(">> [Slot Filling] [Session: {}] Trang thai slots truoc khi cap nhat: {}", conversationId, slotState);

        // 1. Phân tích và cập nhật các Slot từ câu nói hiện tại
        BigDecimal extractedAmount = extractAmount(userPrompt);
        if (extractedAmount != null) {
            slotState.amount = extractedAmount;
            log.info(">> [Slot Filling] Cap nhat [amount] = %,.2f VND", extractedAmount);
        }

        String extractedSender = extractSenderAccount(userPrompt);
        if (extractedSender != null) {
            slotState.senderAccountId = extractedSender;
            log.info(">> [Slot Filling] Cap nhat [senderAccountId] = {}", extractedSender);
        } else if (slotState.senderAccountId == null) {
            slotState.senderAccountId = "ACC-10029384"; // Mặc định tài khoản người dùng đăng nhập
        }

        String extractedReceiver = extractReceiverAccount(userPrompt);
        if (extractedReceiver != null) {
            slotState.receiverAccountNumber = extractedReceiver;
            log.info(">> [Slot Filling] Cap nhat [receiverAccountNumber] = {}", extractedReceiver);
        }

        String extractedBank = extractBankCode(userPrompt);
        if (extractedBank != null) {
            slotState.bankCode = extractedBank;
            log.info(">> [Slot Filling] Cap nhat [bankCode] = {}", extractedBank);
        }

        String extractedDesc = extractDescription(userPrompt);
        if (extractedDesc != null) {
            slotState.description = extractedDesc;
            log.info(">> [Slot Filling] Cap nhat [description] = {}", extractedDesc);
        } else if (slotState.description == null) {
            slotState.description = "Chuyen tien RikkeiPay";
        }

        // 2. Kiểm tra danh sách các Slot còn thiếu (Missing Slots)
        List<String> missingSlots = new ArrayList<>();
        if (slotState.amount == null) {
            missingSlots.add("amount (Số tiền)");
        }
        if (slotState.receiverAccountNumber == null) {
            missingSlots.add("receiverAccountNumber (Số tài khoản người nhận)");
        }
        if (slotState.bankCode == null) {
            missingSlots.add("bankCode (Ngân hàng thụ hưởng)");
        }

        // 3. Xử lý kịch bản: THIẾU THÔNG TIN -> Tuyệt đối không gọi Tool, lịch sự hỏi lại khách hàng
        if (!missingSlots.isEmpty()) {
            log.info(">> [Slot Filling] [Session: {}] Con thieu {} slots: {}. KHONG KICH HOAT TOOL!",
                    conversationId, missingSlots.size(), missingSlots);

            String promptReply;
            if (slotState.amount != null && slotState.receiverAccountNumber == null && slotState.bankCode == null) {
                promptReply = String.format(
                        "Dạ, em đã ghi nhận số tiền chuyển là %,.2f VND từ tài khoản %s. Quý khách vui lòng cung cấp thêm Số tài khoản người nhận và Tên ngân hàng thụ hưởng để em thực hiện giao dịch ạ.",
                        slotState.amount, slotState.senderAccountId
                );
            } else if (slotState.receiverAccountNumber != null && slotState.bankCode == null) {
                promptReply = String.format(
                        "Dạ, em đã ghi nhận số tài khoản nhận là %s. Quý khách vui lòng cho em biết tên Ngân hàng thụ hưởng (ví dụ: Vietcombank, Techcombank, MB,...) ạ.",
                        slotState.receiverAccountNumber
                );
            } else if (slotState.amount == null) {
                promptReply = "Dạ, quý khách vui lòng cho em biết số tiền cần chuyển là bao nhiêu ạ?";
            } else {
                promptReply = "Dạ, để hoàn tất chuyển tiền, quý khách vui lòng cung cấp thêm: " + String.join(", ", missingSlots) + " ạ.";
            }

            return ChatResponseDto.of(conversationId, promptReply, false, null, missingSlots, false, null, modelName);
        }

        // 4. Xử lý kịch bản: ĐÃ ĐỦ TẤT CẢ THÔNG TIN -> Tự động kích hoạt Tool Calling
        log.info(">> [Slot Filling] [Session: {}] DA THU THAP DU TAT CA SLOTS! Tien hanh goi 'bankTransferTool'...", conversationId);

        // Đảm bảo số dư tài khoản nguồn hợp lệ trong Core Banking
        if (coreBankingService.getBalance(slotState.senderAccountId) == null) {
            coreBankingService.setBalance(slotState.senderAccountId, new BigDecimal("50000000.00"));
        }

        TransferRequest request = new TransferRequest(
                slotState.senderAccountId,
                slotState.receiverAccountNumber,
                slotState.bankCode,
                slotState.amount,
                slotState.description
        );

        log.info(">> [Slot Filling] Kich hoat Tool TransferRequest: {}", request);
        TransferResponse transferResponse = bankTransferTool.apply(request);

        String finalReply;
        if (transferResponse.status() == TransferStatus.SUCCESS) {
            finalReply = String.format(
                    "Dạ, em đã thực hiện chuyển khoản thành công số tiền %,.2f VND từ tài khoản %s đến số tài khoản %s tại ngân hàng %s với nội dung '%s'. Mã giao dịch của quý khách là: %s. Cảm ơn quý khách đã sử dụng dịch vụ RikkeiPay!",
                    slotState.amount, slotState.senderAccountId, slotState.receiverAccountNumber, slotState.bankCode, slotState.description, transferResponse.transactionId()
            );
        } else {
            finalReply = String.format(
                    "Rất tiếc, giao dịch chuyển khoản không thành công. Lý do: %s. Quý khách vui lòng kiểm tra lại số dư hoặc thông tin tài khoản.",
                    transferResponse.message()
            );
        }

        // Xóa trạng thái hội thoại sau khi hoàn tất giao dịch để sẵn sàng cho phiên tiếp theo
        conversationSlotStore.remove(conversationId);

        return ChatResponseDto.of(conversationId, finalReply, true, "bankTransferTool", List.of(), true, transferResponse, modelName);
    }

    private BigDecimal extractAmount(String text) {
        // Chỉ trích xuất số tiền nếu có từ khóa tiền tệ (k, nghìn, triệu, vnd, đ, dong) hoặc đứng sau từ chuyển/gửi
        Pattern pattern = Pattern.compile("(?:chuyển|chuyen|gửi|gui|tiền|tien|số tiền|so tien)?\\s*(\\d[\\d.,]*)\\s*(VND|đ|k|nghìn|nghin|triệu|trieu|tr|m|dong|vnd)\\b", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            String numStr = matcher.group(1).replace(",", "").replace(".", "");
            String unit = matcher.group(2).toLowerCase();
            try {
                BigDecimal value = new BigDecimal(numStr);
                if (unit.equals("k") || unit.startsWith("nghìn") || unit.startsWith("nghin")) {
                    value = value.multiply(new BigDecimal("1000"));
                } else if (unit.startsWith("triệu") || unit.startsWith("trieu") || unit.equals("tr") || unit.equals("m")) {
                    value = value.multiply(new BigDecimal("1000000"));
                }
                return value;
            } catch (Exception ignored) {}
        }
        return null;
    }

    private String extractSenderAccount(String text) {
        Pattern pattern = Pattern.compile("(?:từ|tu|from)\\s+(?:tài khoản|tai khoan|tk|stk)?\\s*([A-Za-z0-9_-]+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).toUpperCase();
        }
        return null;
    }

    private String extractReceiverAccount(String text) {
        // Tìm cụm: "tài khoản nhận là 123456", "đến STK 987654321", "cho 123456"
        Pattern pattern = Pattern.compile("(?:đến|den|to|cho|tài khoản nhận là|tai khoan nhan la|tài khoản nhận|stk nhận là|stk nhan la|stk|số tài khoản|stk:)\\s*([0-9]{6,20})", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        // Fallback: tìm chuỗi 6-20 số đứng trước hoặc sau ngân hàng
        Pattern fallbackPattern = Pattern.compile("\\b([0-9]{6,20})\\b");
        Matcher fallbackMatcher = fallbackPattern.matcher(text);
        while (fallbackMatcher.find()) {
            String candidate = fallbackMatcher.group(1);
            if (!candidate.endsWith("000") || candidate.length() >= 6) {
                return candidate;
            }
        }
        return null;
    }

    private String extractBankCode(String text) {
        String upper = text.toUpperCase();
        for (Map.Entry<String, String> entry : BANK_NAME_MAPPING.entrySet()) {
            if (upper.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String extractDescription(String text) {
        Pattern pattern = Pattern.compile("(?:nội dung|noi dung|ghi chú|content)\\s*(?:là|la|:)?\\s*([^\",.!?\\n]+)", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * Lớp lưu trữ trạng thái các Slots trong một phiên hội thoại
     */
    private static class TransferSlotState {
        String senderAccountId;
        String receiverAccountNumber;
        String bankCode;
        BigDecimal amount;
        String description;

        @Override
        public String toString() {
            return String.format("[sender=%s, receiver=%s, bank=%s, amount=%s, desc=%s]",
                    senderAccountId, receiverAccountNumber, bankCode, amount, description);
        }
    }
}
