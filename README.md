# RikkeiPay Assistant Suite - Bài 1: Thiết Kế DTO & Ràng Buộc Dữ Liệu Giao Dịch Chuyển Khoản

Hệ thống: **RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)**  
Vai trò: **AI Integration Engineer**

---

## 1. Giới thiệu dự án

Trong kiến trúc hệ thống RikkeiPay, **AI Agent** trích xuất thông tin người dùng yêu cầu từ ngôn ngữ tự nhiên (Function Calling / Tool Calling). Dữ liệu này cần được chuẩn hóa qua các đối tượng DTO (**Data Transfer Object**) và xác thực chặt chẽ (**Jakarta Bean Validation**) trước khi gửi sang **Core Banking Service** để đảm bảo:
- **Tính toàn vẹn dữ liệu (Data Integrity):** Không bị mất mát độ chính xác số học (sử dụng `BigDecimal` thay vì `Double`/`Float`).
- **An toàn giao dịch (Transaction Security):** Chặn đứng các hành vi chuyển tiền âm, số tiền dưới hạn mức (<= 10,000 VND), sai định dạng tài khoản hoặc ngân hàng thụ hưởng không hợp lệ.
- **Bất biến (Immutability):** Tận dụng tính năng **Java Record** giúp DTO bất biến, an toàn trong môi trường đa luồng (Multi-threading).

---

## 2. Cấu trúc mã nguồn

```text
ss06/
├── src/
│   ├── main/
│   │   └── java/com/rikkeisoft/rikkeipay/
│   │       ├── RikkeiPayApplication.java            # Entry point chính
│   │       ├── dto/
│   │       │   ├── TransferRequest.java             # Java Record yêu cầu chuyển khoản + Validation
│   │       │   └── TransferResponse.java            # Java Record kết quả giao dịch Core Banking
│   │       ├── enums/
│   │       │   └── TransferStatus.java              # Enum trạng thái (SUCCESS, FAILED)
│   │       ├── validation/
│   │       │   ├── ValidBankCode.java               # Custom Annotation kiểm tra mã ngân hàng
│   │       │   └── BankCodeValidator.java           # ConstraintValidator xử lý danh sách ngân hàng
│   │       └── demo/
│   │           └── TransferValidationDemo.java      # Chương trình giả lập chạy kiểm thử Console
│   └── test/
│       └── java/com/rikkeisoft/rikkeipay/dto/
│           └── TransferRequestValidationTest.java   # Bộ kiểm thử tự động JUnit 5 + AssertJ
├── build.gradle                                     # Cấu hình Gradle build
├── pom.xml                                          # Cấu hình Maven build
├── settings.gradle
└── README.md
```

---

## 3. Chi tiết DTO & Ràng buộc Validation

### 3.1. `TransferRequest` (Record)

| Thuộc tính | Kiểu dữ liệu | Validation Annotations | Ý nghĩa / Ràng buộc |
| :--- | :--- | :--- | :--- |
| `senderAccountId` | `String` | `@NotBlank` | ID tài khoản nguồn của người dùng đăng nhập, không được để trống |
| `receiverAccountNumber` | `String` | `@NotBlank`, `@Pattern(regexp = "^[0-9]{6,20}$")` | Số tài khoản người nhận, gồm 6 - 20 chữ số |
| `bankCode` | `String` | `@NotBlank`, `@ValidBankCode` | Mã ngân hàng nhận (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB) |
| `amount` | `BigDecimal` | `@NotNull`, `@DecimalMin(value = "10000.00", inclusive = false)`, `@Digits(...)` | Số tiền chuyển khoản phải **lớn hơn 10,000 VND** (tối thiểu từ 10,001 VND) |
| `description` | `String` | `@Size(max = 255)` | Nội dung chuyển khoản tối đa 255 ký tự |

### 3.2. `TransferResponse` (Record)

| Thuộc tính | Kiểu dữ liệu | Ý nghĩa |
| :--- | :--- | :--- |
| `transactionId` | `String` | Mã định danh giao dịch duy nhất |
| `status` | `TransferStatus` | Trạng thái giao dịch (`SUCCESS` hoặc `FAILED`) |
| `message` | `String` | Thông báo chi tiết kết quả từ Core Banking |
| `timestamp` | `LocalDateTime` | Thời điểm thực hiện giao dịch |

---

## 4. Hướng dẫn cài đặt & Chạy ứng dụng

### 4.1. Chạy chương trình Demo Console

```bash
# Sử dụng Gradle Wrapper
./gradlew run -q

# Hoặc trên Windows PowerShell
.\gradlew.bat run -q
```

### 4.2. Chạy bộ kiểm thử tự động JUnit 5

```bash
# Chạy toàn bộ Unit Tests
./gradlew test --info
```

---

## 5. Kết quả kiểm thử & Minh chứng thực tế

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
>> Core Banking Response: TransferResponse[transactionId=ERR-1A1DDA08, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=...]

================================================================================
 [TEST CASE 4] Mã ngân hàng nhận không hợp lệ (BANK_FAKE_XYZ)
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=19034567890123, bankCode=BANK_FAKE_XYZ, amount=200000, description=Chuyen khoan lien ngan hang]
 [STATUS]: [X] VALIDATION FAILED! Phat hien 1 vi pham rang buoc:
   #1. Thuoc tinh: [bankCode] | Gia tri sai: [BANK_FAKE_XYZ] | Thong diep: Mã ngân hàng nhận (bankCode) không nằm trong danh sách hợp lệ (Hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB, STB, HDB, OCB, SHB, MSB, VIB, AGR, LPB)
>> Core Banking Response: TransferResponse[transactionId=ERR-36FD09CF, status=FAILED, message=Du lieu chuyen khoan khong hop le, bi chan boi Validation Gateway., timestamp=...]

================================================================================
 [TEST CASE 6] Request hợp lệ hoàn chỉnh -> Chuyển khoản thành công
================================================================================
>> Input DTO: TransferRequest[senderAccountId=ACC-10029384, receiverAccountNumber=19036789234012, bankCode=MB, amount=1500000.00, description=Chuyen tien thue nha thang 8/2026]
 [STATUS]: [V] VALIDATION PASSED! Du lieu hop le, tien hanh goi Core Banking...
>> Core Banking Response: TransferResponse[transactionId=TXN-1787157887508-E0076D, status=SUCCESS, message=Chuyen thanh cong 1,500,000.00 VND den STK 19036789234012 (MB)., timestamp=...]
```
