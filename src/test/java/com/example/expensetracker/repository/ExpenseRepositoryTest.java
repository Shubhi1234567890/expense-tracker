package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.ANY
)
class ExpenseRepositoryTest {

    @Autowired
    private ExpenseRepository repository;


    // TEST 1: CALCULATE TOTAL EXPENSES

    @Test
    void testCalculateTotalExpenses() {

        // Arrange

        Expense expense1 = new Expense();

        expense1.setTitle("Lunch");
        expense1.setAmount(new BigDecimal("150.00"));
        expense1.setCategory(ExpenseCategory.FOOD);
        expense1.setExpenseDate(LocalDate.now());
        expense1.setDescription("Office lunch");

        Expense expense2 = new Expense();

        expense2.setTitle("Book");
        expense2.setAmount(new BigDecimal("450.00"));
        expense2.setCategory(ExpenseCategory.SHOPPING);
        expense2.setExpenseDate(LocalDate.now());
        expense2.setDescription("Study book");

        repository.save(expense1);
        repository.save(expense2);

        repository.flush();


        // Act

        BigDecimal total =
                repository.calculateTotalExpenses();


        // Assert

        assertNotNull(total);

        assertEquals(
            0,
            new BigDecimal("600.00").compareTo(total)
        );
    }


    // TEST 2: TOTAL WHEN DATABASE IS EMPTY

    @Test
    void testCalculateTotalExpensesWhenEmpty() {

        // Arrange

        repository.deleteAll();
        repository.flush();


        // Act

        BigDecimal total =
                repository.calculateTotalExpenses();


        // Assert

        assertNotNull(total);

        assertEquals(
            0,
            BigDecimal.ZERO.compareTo(total)
        );
    }
}