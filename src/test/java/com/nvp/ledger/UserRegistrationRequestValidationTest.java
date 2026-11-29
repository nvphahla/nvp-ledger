/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.dto.UserRegistrationRequest; // the object the register form sends to the backend
import jakarta.validation.ConstraintViolation; // one broken rule, holds the field name and the message
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// plain unit test, no spring and no database it only checks the validation annotations on the request class
class UserRegistrationRequestValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll // runs once before the first test, needs to be static
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator(); // this is what actually checks the annotations
    }

    @AfterAll // runs once after the last test
    static void closeValidatorFactory() {
        validatorFactory.close(); // frees up the resources the factory was holding
    }

    @Test
    void acceptsValidAsciiPassword() {
        assertTrue(validatePassword("Password123!").isEmpty()); // empty set means no rules were broken
    }

    @Test
    void rejectsAsciiPasswordLongerThanSeventyTwoBytes() {
        // 73 plain letters is 73 bytes, one over the limit
        Set<ConstraintViolation<UserRegistrationRequest>> violations = validatePassword("a".repeat(73));

        assertHasUtf8ByteLimitViolation(violations);
    }

    @Test
    void rejectsMultiBytePasswordThatFitsCharacterLimitButExceedsByteLimit() {
        String password = "é".repeat(37); // é takes 2 bytes in UTF-8 so this is 37 characters but 74 bytes

        // these two asserts prove the test setup is right before we test the validator
        assertTrue(password.length() <= 72); // passes a plain character count check
        assertEquals(74, password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length); // but fails the byte check

        Set<ConstraintViolation<UserRegistrationRequest>> violations = validatePassword(password);

        assertHasUtf8ByteLimitViolation(violations); // so the validator has to be counting bytes, not characters
    }

    @Test
    void acceptsPasswordsAtCharacterAndUtf8ByteBoundaries() {
        // exactly on the limit should still pass
        assertTrue(validatePassword("a".repeat(72)).isEmpty()); // 72 characters and 72 bytes
        assertTrue(validatePassword("é".repeat(36)).isEmpty()); // 36 characters but exactly 72 bytes
    }

    // builds a request that is valid in every way except the password we pass in
    private Set<ConstraintViolation<UserRegistrationRequest>> validatePassword(String password) {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Valid User"); // fine on purpose so only the password can cause a violation
        request.setEmail("valid@example.com");
        request.setPassword(password);
        return validator.validate(request); // returns every rule that was broken
    }

    // passes only if the password field has the exact byte limit message
    private void assertHasUtf8ByteLimitViolation(
            Set<ConstraintViolation<UserRegistrationRequest>> violations) {
        assertTrue(violations.stream().anyMatch(violation ->
                "password".equals(violation.getPropertyPath().toString()) // which field broke the rule
                        && "Password cannot exceed 72 UTF-8 bytes.".equals(violation.getMessage()))); // and the message has to match exactly
    }
}