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
