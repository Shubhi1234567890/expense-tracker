package com.example.expensetracker.mapper;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseMapperTest {

    private ExpenseMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ExpenseMapper();
    }

    @ParameterizedTest
    @CsvSource({
        "Lunch, 150.00, FOOD, 2026-12-08, Office cafeteria",
        "Dinner, 300.00, FOOD, 2026-12-09, Restaurant",
        "Shopping, 1500.00, SHOPPING, 2026-12-10, Clothes",
        "Bus, 50.00, TRAVEL, 2026-12-10, Office commute"
    })
    void testToEntity(
            String title,
            BigDecimal amount,
            ExpenseCategory category,
            LocalDate expenseDate,
            String description) {

        // Arrange

        ExpenseRequestDTO request = new ExpenseRequestDTO();

        request.setTitle(title);
        request.setAmount(amount);
        request.setCategory(category);
        request.setExpenseDate(expenseDate);
        request.setDescription(description);

        // Act

        Expense expense = mapper.toEntity(request);

        // Assert

        assertNotNull(expense);
        assertNull(expense.getId());

        assertEquals(title, expense.getTitle());
        assertEquals(amount, expense.getAmount());
        assertEquals(category, expense.getCategory());
        assertEquals(expenseDate, expense.getExpenseDate());
        assertEquals(description, expense.getDescription());
    }
}