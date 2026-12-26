package com.example.expensetracker.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseRequestDTOTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    // NEGATIVE AND ZERO AMOUNTS

    @ParameterizedTest
    @ValueSource(strings = {"-100", "-1", "0"})
    void testInvalidAmount(String amount) {

        ExpenseRequestDTO request = new ExpenseRequestDTO();

        request.setAmount(new BigDecimal(amount));

        assertFalse(
            validator.validateProperty(request, "amount")
                    .isEmpty()
        );
    }

    // NULL AMOUNT

    @Test
    void testNullAmount() {

        ExpenseRequestDTO request = new ExpenseRequestDTO();

        request.setAmount(null);

        assertFalse(
            validator.validateProperty(request, "amount")
                    .isEmpty()
        );
    }

    // VALID AMOUNTS

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "100", "500.50"})
    void testValidAmount(String amount) {

        ExpenseRequestDTO request = new ExpenseRequestDTO();

        request.setAmount(new BigDecimal(amount));

        assertTrue(
            validator.validateProperty(request, "amount")
                    .isEmpty()
        );
    }

    // INVALID AMOUNT PRECISION

    @ParameterizedTest
    @ValueSource(strings = {"100.123", "123456789.00"})
    void testInvalidAmountPrecision(String amount) {

        ExpenseRequestDTO request = new ExpenseRequestDTO();

        request.setAmount(new BigDecimal(amount));

        assertFalse(
            validator.validateProperty(request, "amount")
                    .isEmpty()
        );
    }

    @AfterAll
    static void tearDown() {

        factory.close();
    }
}