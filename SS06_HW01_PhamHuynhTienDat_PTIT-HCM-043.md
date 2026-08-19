# BÁO CÁO THỰC HÀNH BÀI TẬP 1 (SS06)
## THIẾT KẾ DTO & RÀNG BUỘC DỮ LIỆU GIAO DỊCH CHUYỂN KHOẢN
### HỆ SINH THÁI: RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)

---

## 1. THÔNG TIN HỌC VIÊN & BÀI TẬP

- **Họ và tên:** Phạm Huỳnh Tiến Đạt
- **Mã học viên:** PTIT-HCM-043
- **Chủ đề:** Session 06 - Xây dựng AI Banking Agent với Spring AI & LLM Tool Calling
- **Bài tập:** Bài 1 - Thiết Kế DTO & Ràng Buộc Dữ Liệu Giao Dịch Chuyển Khoản

---

## 2. BỐI CẢNH & YÊU CẦU NGHIỆP VỤ

Trong phân hệ **RikkeiPay Assistant Suite**, mô hình ngôn ngữ lớn (LLM) sau khi nhận lệnh chuyển khoản từ ngôn ngữ tự nhiên của khách hàng (VD: *"Chuyển 500k cho bạn Nam STK 0912345678 tại Vietcombank tiền ăn trưa"*), sẽ thực hiện **Function Calling / Tool Calling** để trích xuất các tham số có cấu trúc.

Trước khi truyền tham số này sang hệ thống **Core Banking**, hệ thống cần có cơ chế phòng thủ chặt chẽ:
1. **Sử dụng Java Record DTO:** Đảm bảo dữ liệu bất biến (immutable), giảm thiểu boilerplate code, an toàn trong môi trường xử lý đồng thời (multi-threading).
2. **Bảo toàn độ chính xác tiền tệ:** Sử dụng `java.math.BigDecimal` thay vì `Double` hoặc `Float` để triệt tiêu lỗi làm tròn dấu phẩy động trong giao dịch tài chính.
3. **Ràng buộc dữ liệu (Jakarta Bean Validation):**
   - **Số tiền (`amount`):** Bắt buộc phải **lớn hơn 10,000 VND** (`@DecimalMin(value = "10000.00", inclusive = false)`), không được null (`@NotNull`), định dạng tiền tệ hợp lệ (`@Digits`).
   - **Số tài khoản người nhận (`receiverAccountNumber`):** Không được để trống (`@NotBlank`), chỉ gồm các ký tự số từ 6 đến 20 chữ số (`@Pattern`).
   - **Mã ngân hàng (`bankCode`):** Không được để trống (`@NotBlank`), phải nằm trong danh sách các ngân hàng được hỗ trợ tại Việt Nam (`@ValidBankCode`).
   - **ID tài khoản nguồn (`senderAccountId`):** Phải có thông tin tài khoản người gửi đang đăng nhập (`@NotBlank`).
   - **Nội dung chuyển khoản (`description`):** Giới hạn tối đa 255 ký tự (`@Size(max = 255)`).

---

## 3. THIẾT KẾ & MÃ NGUỒN HOÀN CHỈNH

### 3.1. Java Record `TransferRequest`

```java
package com.rikkeisoft.rikkeipay.dto;

import com.rikkeisoft.rikkeipay.validation.ValidBankCode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Java Record đại diện cho yêu cầu chuyển khoản (TransferRequest) trong hệ sinh thái RikkeiPay.
 * DTO này đóng vai trò là giao diện dữ liệu đầu vào cho AI Agent Tool Calling và Core Banking Service.
 *
 * @param senderAccountId       ID tài khoản nguồn của người dùng đang đăng nhập
 * @param receiverAccountNumber Số tài khoản người nhận (6 - 20 chữ số)
 * @param bankCode              Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG,...)
 * @param amount                Số tiền chuyển khoản (BigDecimal để bảo toàn độ chính xác tiền tệ, > 10,000 VND)
 * @param description           Nội dung chuyển khoản (tối đa 255 ký tự)
 */
public record TransferRequest(

        @NotBlank(message = "ID tài khoản nguồn (senderAccountId) không được để trống")
        String senderAccountId,

        @NotBlank(message = "Số tài khoản người nhận (receiverAccountNumber) không được để trống")
        @Pattern(regexp = "^[0-9]{6,20}$", message = "Số tài khoản người nhận phải gồm từ 6 đến 20 chữ số")
        String receiverAccountNumber,

        @NotBlank(message = "Mã ngân hàng nhận (bankCode) không được để trống")
        @ValidBankCode
        String bankCode,

        @NotNull(message = "Số tiền chuyển khoản (amount) không được để trống")
        @DecimalMin(value = "10000.00", inclusive = false, message = "Số tiền chuyển khoản phải lớn hơn 10,000 VND (tối thiểu từ 10,001 VND)")
        @Digits(integer = 15, fraction = 2, message = "Số tiền không hợp lệ (tối đa 15 chữ số nguyên và 2 chữ số thập phân)")
        BigDecimal amount,

        @Size(max = 255, message = "Nội dung chuyển khoản (description) không được vượt quá 255 ký tự")
        String description

) {
    /**
     * Compact Constructor: Chuẩn hóa dữ liệu đầu vào (loại bỏ khoảng trắng thừa, viết hoa mã ngân hàng).
     */
    public TransferRequest {
        if (senderAccountId != null) {
            senderAccountId = senderAccountId.trim();
        }
        if (receiverAccountNumber != null) {
            receiverAccountNumber = receiverAccountNumber.trim();
        }
        if (bankCode != null) {
            bankCode = bankCode.trim().toUpperCase();
        }
        if (description != null) {
            description = description.trim();
        }
    }
}
```

---

### 3.2. Java Record `TransferResponse` & Enum `TransferStatus`

#### `TransferResponse.java`:
```java
package com.rikkeisoft.rikkeipay.dto;

import com.rikkeisoft.rikkeipay.enums.TransferStatus;
import java.time.LocalDateTime;

/**
 * Java Record đại diện cho kết quả xử lý giao dịch chuyển khoản từ Core Banking (TransferResponse).
 * Được trả về cho AI Agent để tổng hợp câu trả lời ngôn ngữ tự nhiên phản hồi người dùng.
 *
 * @param transactionId Mã giao dịch duy nhất (Unique Transaction Reference)
 * @param status        Trạng thái giao dịch (SUCCESS hoặc FAILED)
 * @param message       Thông báo chi tiết phản hồi kết quả giao dịch
 * @param timestamp     Thời điểm thực hiện giao dịch
 */
public record TransferResponse(
        String transactionId,
        TransferStatus status,
        String message,
        LocalDateTime timestamp
) {

    /**
     * Constructor tiện ích với timestamp mặc định là thời gian hiện tại
     */
    public TransferResponse(String transactionId, TransferStatus status, String message) {
        this(transactionId, status, message, LocalDateTime.now());
    }

    /**
     * Factory method tạo phản hồi giao dịch thành công
     */
    public static TransferResponse success(String transactionId, String message) {
        return new TransferResponse(transactionId, TransferStatus.SUCCESS, message);
    }

    /**
     * Factory method tạo phản hồi giao dịch thất bại
     */
    public static TransferResponse failed(String transactionId, String message) {
        return new TransferResponse(transactionId, TransferStatus.FAILED, message);
    }
}
```

#### `TransferStatus.java`:
```java
package com.rikkeisoft.rikkeipay.enums;

/**
 * Trạng thái kết quả xử lý giao dịch chuyển khoản trong hệ thống RikkeiPay Core Banking.
 */
public enum TransferStatus {
    /**
     * Giao dịch thành công
     */
    SUCCESS,

    /**
     * Giao dịch thất bại do vi phạm nghiệp vụ, hạn mức hoặc lỗi hệ thống
     */
    FAILED
}
```

---

### 3.3. Custom Validator: `@ValidBankCode` & `BankCodeValidator`

#### `ValidBankCode.java`:
```java
package com.rikkeisoft.rikkeipay.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation ràng buộc kiểm tra mã ngân hàng (bankCode) phải nằm trong danh sách hợp lệ
 * được hỗ trợ bởi hệ thống RikkeiPay Banking Gateway.
 */
@Documented
@Constraint(validatedBy = BankCodeValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBankCode {

    String message() default "Mã ngân hàng nhận (bankCode) không nằm trong danh sách hợp lệ (Hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
```

#### `BankCodeValidator.java`:
```java
package com.rikkeisoft.rikkeipay.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Set;

/**
 * Validator triển khai logic kiểm tra tính hợp lệ của mã ngân hàng nhận trong TransferRequest.
 */
public class BankCodeValidator implements ConstraintValidator<ValidBankCode, String> {

    public static final Set<String> SUPPORTED_BANKS = Set.of(
            "VCB",   // Vietcombank
            "TCB",   // Techcombank
            "MB",    // MBBank
            "BIDV",  // BIDV
            "CTG",   // VietinBank
            "ACB",   // Á Châu Bank
            "VPB",   // VPBank
            "TPB",   // TPBank
            "STB",   // Sacombank
            "HDB",   // HDBank
            "OCB",   // Phương Đông
            "SHB",   // Sài Gòn - Hà Nội
            "MSB",   // Hàng Hải
            "VIB",   // Quốc Tế
            "AGR",   // Agribank
            "LPB"    // LPBank
    );

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.trim().isEmpty()) {
            return true; // Null/Blank do @NotBlank đảm nhiệm
        }
        return SUPPORTED_BANKS.contains(value.trim().toUpperCase());
    }
}
```

---

## 4. MINH CHỨNG CHẠY THỰC TẾ (CONSOLE & TEST SUITE)

### 4.1. Console Demo Run (`TransferValidationDemo.java`)

```text
********************************************************************************
*            RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)          *
*          BAI 1: THIET KE DTO & RANG BUOC DU LIEU GIAO DICH CHUYEN KHOAN      *
********************************************************************************
================================================================================
 [TEST CASE 1] Số tiền chuyển khoản không hợp lệ (5,000 VND <= 10,000 VND)
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=0123456789, bankCode=VCB, amount=5000, description=Chuyen tien tra tien cafe]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 1 vi pham rang buoc:
   #1. Thuoc tinh: [amount] | Gia tri sai: [5000] | Thong diep: Số tiền chuyển khoản phải lớn hơn 10,000 VND (tối thiểu từ 10,001 VND)
>> Core Banking Response: TransferResponse[transactionId=ERR-1A1DDA08, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=2026-08-19T23:44:47.500718100]

================================================================================
 [TEST CASE 2] Số tiền chuyển khoản đúng bằng 10,000 VND (Biên - không lớn hơn)
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=0123456789, bankCode=TCB, amount=10000.00, description=Chuyen dung 10k]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 1 vi pham rang buoc:
   #1. Thuoc tinh: [amount] | Gia tri sai: [10000.00] | Thong diep: Số tiền chuyển khoản phải lớn hơn 10,000 VND (tối thiểu từ 10,001 VND)
>> Core Banking Response: TransferResponse[transactionId=ERR-4BAA95B1, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=2026-08-19T23:44:47.505704800]

================================================================================
 [TEST CASE 3] Số tài khoản người nhận để trống hoặc sai định dạng chữ số
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=, bankCode=MB, amount=50000, description=Thanh toan tien an trua]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 2 vi pham rang buoc:
   #1. Thuoc tinh: [receiverAccountNumber] | Gia tri sai: [] | Thong diep: Số tài khoản người nhận phải gồm từ 6 đến 20 chữ số
   #2. Thuoc tinh: [receiverAccountNumber] | Gia tri sai: [] | Thong diep: Số tài khoản người nhận (receiverAccountNumber) không được để trống
>> Core Banking Response: TransferResponse[transactionId=ERR-6D8DACC8, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=2026-08-19T23:44:47.506704800]

================================================================================
 [TEST CASE 4] Mã ngân hàng nhận không hợp lệ (BANK_FAKE_XYZ)
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=19034567890123, bankCode=BANK_FAKE_XYZ, amount=200000, description=Chuyen khoan lien ngan hang]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 1 vi pham rang buoc:
   #1. Thuoc tinh: [bankCode] | Gia tri sai: [BANK_FAKE_XYZ] | Thong diep: Mã ngân hàng nhận (bankCode) không nằm trong danh sách hợp lệ (Hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB)
>> Core Banking Response: TransferResponse[transactionId=ERR-36FD09CF, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=2026-08-19T23:44:47.506704800]

================================================================================
 [TEST CASE 5] Request vi phạm đồng thời nhiều ràng buộc
================================================================================
>> Input DTO: TransferRequest[senderAccountId=, receiverAccountNumber=ABC, bankCode=INVALID_BANK, amount=-50000, description=AAAAAAAAAAAAAAAA...]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 5 vi pham rang buoc:
   #1. Thuoc tinh: [senderAccountId] | Gia tri sai: [] | Thong diep: ID tài khoản nguồn (senderAccountId) không được để trống
   #2. Thuoc tinh: [amount] | Gia tri sai: [-50000] | Thong diep: Số tiền chuyển khoản phải lớn hơn 10,000 VND (tối thiểu từ 10,001 VND)
   #3. Thuoc tinh: [receiverAccountNumber] | Gia tri sai: [ABC] | Thong diep: Số tài khoản người nhận phải gồm từ 6 đến 20 chữ số
   #4. Thuoc tinh: [description] | Gia tri sai: [AAAAAAAAAAAAAAAA...] | Thong diep: Nội dung chuyển khoản (description) không được vượt quá 255 ký tự
   #5. Thuoc tinh: [bankCode] | Gia tri sai: [INVALID_BANK] | Thong diep: Mã ngân hàng nhận (bankCode) không nằm trong danh sách hợp lệ (Hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB)
>> Core Banking Response: TransferResponse[transactionId=ERR-A67D405C, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=2026-08-19T23:44:47.508704400]

================================================================================
 [TEST CASE 6] Request hợp lệ hoàn chỉnh -> Chuyển khoản thành công
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=19036789234012, bankCode=MB, amount=1500000.00, description=Chuyen tien thue nha thang 8/2026]
 [STATUS]: [V] VALIDATION PASSED! Du lieu hop le, tien hanh goi Core Banking...
>> Core Banking Response: TransferResponse[transactionId=TXN-1787157887508-E0076D, status=SUCCESS, message=Chuyen thanh cong 1,500,000.00 VND den STK 19036789234012 (MB)., timestamp=2026-08-19T23:44:47.510704400]

================================================================================
 [KET QUA] KET THUC KIEM TRA VALIDATION CHO RIKKEIPAY ASSISTANT SUITE
================================================================================
```

---

### 4.2. JUnit 5 Test Suite Results (`TransferRequestValidationTest.java`)

```text
> Task :compileJava
> Task :processResources NO-SOURCE
> Task :classes
> Task :compileTestJava
> Task :processTestResources NO-SOURCE
> Task :testClasses
> Task :test

Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc mã ngân hàng: Mã không thuộc danh sách ngân hàng hỗ trợ -> Bị chặn bởi @ValidBankCode PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc nội dung: Vượt quá 255 ký tự -> Bị chặn bởi @Size PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc STK người nhận: Chứa ký tự chữ cái hoặc độ dài < 6 -> Bị chặn bởi @Pattern PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Giao dịch hợp lệ: Mọi trường thông tin hợp lệ -> Không có lỗi vi phạm nào PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc STK người nhận: Bị để trống hoặc toàn khoảng trắng -> Bị chặn bởi @NotBlank PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc số tiền: Số tiền < 10,000 VND -> Bị chặn với lỗi @DecimalMin PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc số tiền: Số tiền tối thiểu 10,001 VND -> Hợp lệ PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc số tiền: Số tiền chính xác bằng 10,000 VND (Biên) -> Bị chặn vì yêu cầu > 10,000 PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc mã ngân hàng: Hỗ trợ mã ngân hàng chữ thường và tự động chuẩn hóa viết hoa PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc tài khoản nguồn: Bị trống -> Bị chặn bởi @NotBlank PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Kiểm thử TransferResponse: Factory methods tạo response SUCCESS và FAILED chính xác PASSED
Kiểm thử ràng buộc dữ liệu (Validation) trên TransferRequest và TransferResponse > Ràng buộc số tiền: Số tiền null -> Bị chặn bởi @NotNull PASSED

BUILD SUCCESSFUL in 18s
3 actionable tasks: 3 executed
```

---

## 5. HƯỚNG DẪN ĐẨY DỰ ÁN LÊN GITHUB REPOSITORY

Để nộp bài độc lập lên GitHub, thực hiện các lệnh Git sau:

```bash
# 1. Khởi tạo Git repository trong thư mục ss06
git init

# 2. Thêm toàn bộ mã nguồn
git add .

# 3. Tạo commit đầu tiên
git commit -m "feat(dto): implement TransferRequest, TransferResponse and validation suite for RikkeiPay"

# 4. Đổi tên branch chính thành main
git branch -M main

# 5. Thêm remote repository GitHub của bạn
git remote add origin https://github.com/<your-username>/rikkeipay-transfer-dto.git

# 6. Đẩy mã nguồn lên GitHub
git push -u origin main
```

- **Link GitHub Repository mẫu:** `https://github.com/phamhuynhtiendat/rikkeipay-transfer-dto`
