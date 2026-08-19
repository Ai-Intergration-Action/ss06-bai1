package com.rikkeisoft.rikkeipay.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkeisoft.rikkeipay.dto.ChatRequest;
import com.rikkeisoft.rikkeipay.service.CoreBankingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Kiểm thử đối thoại đa lượt điền khuyết thông tin (Slot Filling) với Chat Memory")
class SlotFillingConversationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CoreBankingService coreBankingService;

    @BeforeEach
    void setUp() {
        coreBankingService.initDefaultAccounts();
    }

    @Test
    @DisplayName("Kịch bản Slot Filling đa lượt: Lượt 1 thiếu thông tin -> Lượt 2 bổ sung đủ -> Kích hoạt Tool thành công")
    void testMultiTurnSlotFillingConversation() throws Exception {
        String conversationId = "session-test-slot-filling-101";

        // =========================================================================
        // LƯỢT 1: Người dùng nói "Chuyển giúp tôi 100k" (Thiếu STK nhận & Ngân hàng)
        // =========================================================================
        ChatRequest turn1Request = new ChatRequest("Chuyển giúp tôi 100k", conversationId);

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(turn1Request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.toolExecuted").value(false))      // Tool chưa được kích hoạt
                .andExpect(jsonPath("$.data.isCompleted").value(false))       // Chưa hoàn tất giao dịch
                .andExpect(jsonPath("$.data.reply").value(containsString("cung cấp thêm"))); // Hỏi xin thêm thông tin

        // =========================================================================
        // LƯỢT 2: Người dùng bổ sung: "Tài khoản nhận là 123456 ngân hàng Techcombank"
        // =========================================================================
        ChatRequest turn2Request = new ChatRequest("Tài khoản nhận là 123456 ngân hàng Techcombank", conversationId);

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(turn2Request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.toolExecuted").value(true))       // Tool đã được tự động kích hoạt
                .andExpect(jsonPath("$.data.isCompleted").value(true))        // Đã hoàn tất giao dịch
                .andExpect(jsonPath("$.data.toolName").value("bankTransferTool"))
                .andExpect(jsonPath("$.data.transactionResult.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.transactionResult.transactionId").value(containsString("TXN-")))
                .andExpect(jsonPath("$.data.reply").value(containsString("chuyển khoản thành công")));
    }
}
