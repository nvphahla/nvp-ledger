package com.nvp.ledger.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

// Validates a string against the byte limit used by BCrypt
@Documented
@Constraint(validatedBy = MaxUtf8Bytes.Validator.class)
@Target({FIELD, ANNOTATION_TYPE})
@Retention(RUNTIME)
public @interface MaxUtf8Bytes {

    String message() default "Value exceeds the allowed UTF-8 byte length.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    int value();

    class Validator implements ConstraintValidator<MaxUtf8Bytes, String> {

        private int maximumBytes;

        @Override
        public void initialize(MaxUtf8Bytes constraint) {
            maximumBytes = constraint.value();
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || value.getBytes(StandardCharsets.UTF_8).length <= maximumBytes;
        }
    }
}
