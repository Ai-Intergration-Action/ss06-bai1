package com.rikkeisoft.rikkeipay.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkeisoft.rikkeipay.dto.ChatRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Kiểm thử tích hợp REST API BankingAgentController (/api/v1/agent/chat)")
class BankingAgentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /api/v1/agent/chat: Người dùng gửi yêu cầu chuyển khoản đầy đủ -> Kích hoạt tool thành công")
    void testChatEndpoint_WithFullTransferPrompt_ReturnsSuccess() throws Exception {
        String prompt = "Chuyển 500000 VND từ tài khoản ACC-123 đến tài khoản 987654321 tại Vietcombank với nội dung trả tiền ăn";
        ChatRequest request = new ChatRequest(prompt);

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.toolExecuted").value(true))
                .andExpect(jsonPath("$.data.toolName").value("bankTransferTool"))
                .andExpect(jsonPath("$.data.reply").value(containsString("chuyển khoản thành công")))
                .andExpect(jsonPath("$.data.transactionResult.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.transactionResult.transactionId").value(containsString("TXN-")));
    }

    @Test
    @DisplayName("GET /api/v1/agent/chat: Kiểm thử qua GET query parameter -> Trả về kết quả hợp lệ")
    void testChatEndpoint_ViaGetQueryParam_ReturnsSuccess() throws Exception {
        String prompt = "Chuyển 500000 VND từ tài khoản ACC-123 đến tài khoản 987654321 tại Vietcombank với nội dung trả tiền ăn";

        mockMvc.perform(get("/api/v1/agent/chat")
                        .param("prompt", prompt)
                        .accept(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.toolExecuted").value(true));
    }

    @Test
    @DisplayName("POST /api/v1/agent/chat: Prompt rỗng -> Bị chặn với lỗi HTTP 400 Bad Request")
    void testChatEndpoint_EmptyPrompt_ReturnsBadRequest() throws Exception {
        ChatRequest request = new ChatRequest("   ");

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
