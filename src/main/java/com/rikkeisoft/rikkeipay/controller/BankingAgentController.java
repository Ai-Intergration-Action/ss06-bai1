package com.rikkeisoft.rikkeipay.controller;

import com.rikkeisoft.rikkeipay.dto.ApiResponse;
import com.rikkeisoft.rikkeipay.dto.ChatRequest;
import com.rikkeisoft.rikkeipay.dto.ChatResponseDto;
import com.rikkeisoft.rikkeipay.service.BankingAgentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller tiếp nhận các yêu cầu trò chuyện từ người dùng cuối,
 * chuyển tiếp qua Spring AI ChatClient với Chat Memory và kích hoạt Function Calling Tool 'bankTransferTool'.
 */
@RestController
@RequestMapping("/api/v1/agent")
public class BankingAgentController {

    private static final Logger log = LoggerFactory.getLogger(BankingAgentController.class);

    private final BankingAgentService bankingAgentService;

    public BankingAgentController(BankingAgentService bankingAgentService) {
        this.bankingAgentService = bankingAgentService;
    }

    /**
     * Endpoint chính tiếp nhận prompt và conversationId qua HTTP POST JSON Body.
     *
     * @param request ChatRequest chứa câu lệnh và conversationId
     * @return ApiResponse chuẩn hóa chứa kết quả xử lý và thông tin giao dịch
     */
    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ChatResponseDto>> chatWithAgent(@Valid @RequestBody ChatRequest request) {
        String convId = (request.conversationId() != null && !request.conversationId().isBlank())
                ? request.conversationId() : "default-session";
        log.info(">> [BankingAgentController] [POST /api/v1/agent/chat] [Session: {}] Prompt: \"{}\"", convId, request.prompt());

        ChatResponseDto responseDto = bankingAgentService.chat(request.prompt(), convId);
        return ResponseEntity.ok(ApiResponse.success(responseDto, "Xử lý yêu cầu trợ lý ảo ngân hàng thành công"));
    }

    /**
     * Endpoint phụ hỗ trợ kiểm thử nhanh qua HTTP GET Query Parameter.
     *
     * @param prompt         Nội dung tin nhắn người dùng
     * @param conversationId Mã phiên hội thoại (tùy chọn)
     * @return ApiResponse chuẩn hóa
     */
    @GetMapping("/chat")
    public ResponseEntity<ApiResponse<ChatResponseDto>> chatWithAgentViaGet(
            @RequestParam("prompt") String prompt,
            @RequestParam(value = "conversationId", defaultValue = "default-session") String conversationId) {
        log.info(">> [BankingAgentController] [GET /api/v1/agent/chat] [Session: {}] Prompt: \"{}\"", conversationId, prompt);

        ChatResponseDto responseDto = bankingAgentService.chat(prompt, conversationId);
        return ResponseEntity.ok(ApiResponse.success(responseDto, "Xử lý yêu cầu trợ lý ảo ngân hàng thành công"));
    }
}
