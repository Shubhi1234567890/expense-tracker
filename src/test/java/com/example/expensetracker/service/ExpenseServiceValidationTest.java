package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;

import jakarta.validation.ConstraintViolationException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(ExpenseServiceValidationTest.TestConfig.class)
class ExpenseServiceValidationTest {

    @Autowired
    private ExpenseService service;

    @Autowired
    private ExpenseRepository repository;

    @Autowired
    private UserRepository userRepository;

    private ExpenseRequestDTO request;

    @Configuration
    static class TestConfig {

        @Bean
        static MethodValidationPostProcessor methodValidationPostProcessor() {
            return new MethodValidationPostProcessor();
        }

        @Bean
        ExpenseRepository repository() {
            return mock(ExpenseRepository.class);
        }

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        ExpenseMapper mapper() {
            return new ExpenseMapper();
        }

        @Bean
        ExpenseService service(
                ExpenseRepository repository,
                ExpenseMapper mapper,
                UserRepository userRepository) {

            return new ExpenseService(repository, mapper, userRepository);
        }
    }

    @BeforeEach
    void setUp() {
        reset(repository, userRepository);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                "test-user", null, AuthorityUtils.createAuthorityList("ROLE_USER")));
        SecurityContextHolder.setContext(context);

        request = new ExpenseRequestDTO();
        request.setTitle("Lunch");
        request.setAmount(new BigDecimal("150.00"));
        request.setCategory(ExpenseCategory.FOOD);
        request.setExpenseDate(LocalDate.now());
        request.setDescription("Office cafeteria");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // INVALID AMOUNT DURING CREATE
    @ParameterizedTest
    @ValueSource(strings = {"-100", "0"})
    void testAddExpenseWithInvalidAmount(String amount) {
        request.setAmount(new BigDecimal(amount));

        assertThrows(ConstraintViolationException.class, () -> service.addExpense(request));

        // Bean Validation must reject the request before service body execution.
        verifyNoInteractions(repository, userRepository);
    }

    // NULL AMOUNT
    @Test
    void testAddExpenseWithNullAmount() {
        request.setAmount(null);

        assertThrows(ConstraintViolationException.class, () -> service.addExpense(request));

        verifyNoInteractions(repository, userRepository);
    }

    // INVALID AMOUNT DURING UPDATE
    @ParameterizedTest
    @ValueSource(strings = {"-100", "0"})
    void testUpdateExpenseWithInvalidAmount(String amount) {
        request.setAmount(new BigDecimal(amount));
        request.setVersion(0L);

        assertThrows(ConstraintViolationException.class, () -> service.updateExpense(1L, request));

        verifyNoInteractions(repository, userRepository);
    }

    // NULL REQUEST
    @Test
    void testNullRequest() {
        assertThrows(ConstraintViolationException.class, () -> service.addExpense(null));

        verifyNoInteractions(repository, userRepository);
    }
}
