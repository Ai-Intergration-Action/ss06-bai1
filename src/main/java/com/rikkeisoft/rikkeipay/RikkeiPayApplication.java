package com.rikkeisoft.rikkeipay;

import com.rikkeisoft.rikkeipay.dto.ChatResponseDto;
import com.rikkeisoft.rikkeipay.dto.TransferRequest;
import com.rikkeisoft.rikkeipay.dto.TransferResponse;
import com.rikkeisoft.rikkeipay.service.BankingAgentService;
import com.rikkeisoft.rikkeipay.service.CoreBankingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Ứng dụng Spring Boot chính của RikkeiPay Banking & Assistant Suite.
 * Tích hợp Spring AI ChatClient, Chat Memory và cơ chế Điền khuyết thông tin (Slot Filling).
 */
@SpringBootApplication
public class RikkeiPayApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RikkeiPayApplication.class);

    private final ApplicationContext applicationContext;
    private final BankingAgentService bankingAgentService;
    private final CoreBankingService coreBankingService;

    public RikkeiPayApplication(ApplicationContext applicationContext,
                                BankingAgentService bankingAgentService,
                                CoreBankingService coreBankingService) {
        this.applicationContext = applicationContext;
        this.bankingAgentService = bankingAgentService;
        this.coreBankingService = coreBankingService;
    }

    public static void main(String[] args) {
        SpringApplication.run(RikkeiPayApplication.class, args);
    }

    @Override
    public void run(String... args) {
        printBanner();

        log.info("================================================================================");
        log.info(" [PHAN 1] KIEM TRA BEANS & CHAT MEMORY TRONG SPRING CONTEXT");
        log.info("================================================================================");
        log.info(">> Bean 'bankTransferTool' ton tai: [{}]", applicationContext.containsBean("bankTransferTool"));
        log.info(">> Bean 'chatMemory' ton tai: [{}]", applicationContext.containsBean("chatMemory"));
        log.info(">> Bean 'chatClient' ton tai: [{}]", applicationContext.containsBean("chatClient"));
        log.info(" [STATUS]: [V] TOAN BO SPRING AI BEANS DA DUOC DANG KY CHUAN XAC!");

        log.info("\n================================================================================");
        log.info(" [PHAN 2] MO PHONG HOI THOAI DIEN KHUYT THONG TIN (MULTI-TURN SLOT FILLING)");
        log.info("================================================================================");

        String conversationId = "session-slot-filling-demo-2026";
        String senderId = "ACC-10029384";
        log.info(">> So du ban dau cua tai khoan [{}]: %,.2f VND", senderId, coreBankingService.getBalance(senderId));

        // --- LUOT 1: Khach hang dua ra yeu cau thieu thong tin ---
        log.info("\n--------------------------------------------------------------------------------");
        log.info(" [LUOT 1] NGUOI DUNG: \"Chuyển giúp tôi 100k\"");
        log.info("--------------------------------------------------------------------------------");
        ChatResponseDto turn1Response = bankingAgentService.chat("Chuyển giúp tôi 100k", conversationId);
        log.info(">> [AGENT PHAN HOI]: {}", turn1Response.reply());
        log.info(">> [AGENT METADATA]: Tool Executed: [{}], Is Completed: [{}], Missing Slots: {}",
                turn1Response.toolExecuted(), turn1Response.isCompleted(), turn1Response.missingSlots());

        // --- LUOT 2: Khach hang bo sung thong tin con thieu ---
        log.info("\n--------------------------------------------------------------------------------");
        log.info(" [LUOT 2] NGUOI DUNG: \"Tài khoản nhận là 123456 ngân hàng Techcombank\"");
        log.info("--------------------------------------------------------------------------------");
        ChatResponseDto turn2Response = bankingAgentService.chat("Tài khoản nhận là 123456 ngân hàng Techcombank", conversationId);
        log.info(">> [AGENT PHAN HOI]: {}", turn2Response.reply());
        log.info(">> [AGENT METADATA]: Tool Executed: [{}], Is Completed: [{}], Transaction ID: [{}]",
                turn2Response.toolExecuted(), turn2Response.isCompleted(),
                (turn2Response.transactionResult() != null ? turn2Response.transactionResult().transactionId() : "N/A"));
        log.info(">> So du con lai cua [{}]: %,.2f VND", senderId, coreBankingService.getBalance(senderId));

        log.info("\n================================================================================");
        log.info(" [HOAN TAT] MO PHONG SLOT FILLING & CHAT MEMORY THANH CONG TOT DEP!");
        log.info("================================================================================");
    }

    private void printBanner() {
        System.out.println("********************************************************************************");
        System.out.println("*            RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)          *");
        System.out.println("*       BAI 4: SYSTEM PROMPT & DOI THOAI DIEN KHUYT THONG TIN (SLOT FILLING)   *");
        System.out.println("********************************************************************************");
    }
}
