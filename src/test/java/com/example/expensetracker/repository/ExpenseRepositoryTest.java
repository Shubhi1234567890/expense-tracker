package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false"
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

        BigDecimal total =
                repository.calculateTotalExpenses();

        assertNotNull(total);

        assertEquals(
            0,
            new BigDecimal("600.00").compareTo(total)
        );
    }


    // TEST 2: TOTAL WHEN DATABASE IS EMPTY

    @Test
    void testCalculateTotalExpensesWhenEmpty() {

        repository.deleteAll();
        repository.flush();

        BigDecimal total =
                repository.calculateTotalExpenses();

        assertNotNull(total);

        assertEquals(
            0,
            BigDecimal.ZERO.compareTo(total)
        );
    }


    // TEST 3: RETRIEVE FIRST PAGE

    @Test
    void testRetrieveFirstPage() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                0,
                2,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        assertEquals(2, result.getContent().size());

        assertEquals(0, result.getNumber());

        assertEquals(2, result.getSize());

        assertEquals(5L, result.getTotalElements());

        assertEquals(3, result.getTotalPages());

        assertTrue(result.isFirst());

        assertTrue(result.hasNext());

        assertFalse(result.hasPrevious());

        assertEquals(
                "Shopping",
                result.getContent().get(0).getTitle()
        );

        assertEquals(
                "Dinner",
                result.getContent().get(1).getTitle()
        );
    }


    // TEST 4: RETRIEVE SECOND PAGE

    @Test
    void testRetrieveSecondPage() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                1,
                2,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        assertEquals(2, result.getContent().size());

        assertEquals(1, result.getNumber());

        assertEquals(5L, result.getTotalElements());

        assertTrue(result.hasPrevious());

        assertTrue(result.hasNext());

        assertEquals(
                "Travel",
                result.getContent().get(0).getTitle()
        );

        assertEquals(
                "Lunch",
                result.getContent().get(1).getTitle()
        );
    }


    // TEST 5: RETRIEVE LAST PAGE

    @Test
    void testRetrieveLastPage() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                2,
                2,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        assertEquals(1, result.getContent().size());

        assertEquals(2, result.getNumber());

        assertEquals(5L, result.getTotalElements());

        assertTrue(result.isLast());

        assertTrue(result.hasPrevious());

        assertFalse(result.hasNext());

        assertEquals(
                "Breakfast",
                result.getContent().get(0).getTitle()
        );
    }


    // TEST 6: SORT EXPENSES BY DATE - NEWEST FIRST

    @Test
    void testSortExpensesByDateDescending() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                0,
                10,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        List<String> actualTitles =
                result.getContent()
                      .stream()
                      .map(Expense::getTitle)
                      .toList();

        List<String> expectedTitles = List.of(
                "Shopping",
                "Dinner",
                "Travel",
                "Lunch",
                "Breakfast"
        );

        assertEquals(expectedTitles, actualTitles);
    }


    // TEST 7: SORT BY ID WHEN EXPENSE DATES ARE SAME

    @Test
    void testSortByIdWhenDatesAreSame() {

        LocalDate sameDate =
                LocalDate.of(2026, 12, 10);

        Expense firstExpense = repository.save(
                createExpense(
                        "First Expense",
                        "100.00",
                        ExpenseCategory.FOOD,
                        sameDate
                )
        );

        Expense secondExpense = repository.save(
                createExpense(
                        "Second Expense",
                        "200.00",
                        ExpenseCategory.FOOD,
                        sameDate
                )
        );

        repository.flush();

        Pageable pageable = PageRequest.of(
                0,
                10,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        assertEquals(2, result.getContent().size());

        assertTrue(
                secondExpense.getId() > firstExpense.getId()
        );

        assertEquals(
                secondExpense.getId(),
                result.getContent().get(0).getId()
        );

        assertEquals(
                firstExpense.getId(),
                result.getContent().get(1).getId()
        );
    }


    // TEST 8: PAGINATION WHEN DATABASE IS EMPTY

    @Test
    void testPaginationWhenDatabaseIsEmpty() {

        repository.deleteAll();
        repository.flush();

        Pageable pageable = PageRequest.of(
                0,
                10,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        assertTrue(result.isEmpty());

        assertEquals(0L, result.getTotalElements());

        assertEquals(0, result.getTotalPages());

        assertFalse(result.hasNext());

        assertFalse(result.hasPrevious());
    }


    // TEST 9: TOTAL AMOUNT AND COUNT ARE NOT LIMITED
    // TO THE CURRENT PAGE

    @Test
    void testTotalExpensesWithPagination() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                0,
                2,
                getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        BigDecimal total =
                repository.calculateTotalExpenses();

        // Only two records are displayed

        assertEquals(2, result.getContent().size());

        // All five records are counted

        assertEquals(5L, result.getTotalElements());

        assertEquals(5L, repository.count());

        // Total amount includes all five expenses

        assertEquals(
                0,
                new BigDecimal("1500.00").compareTo(total)
        );
    }


    // HELPER METHOD: DEFAULT SORTING

    private Sort getExpenseSort() {

        return Sort.by("expenseDate")
                .descending()
                .and(Sort.by("id").descending());
    }


    // HELPER METHOD: CREATE SAMPLE EXPENSES

    private void createSampleExpenses() {

        repository.saveAll(List.of(

                createExpense(
                        "Travel",
                        "300.00",
                        ExpenseCategory.TRAVEL,
                        LocalDate.of(2026, 12, 10)
                ),

                createExpense(
                        "Breakfast",
                        "100.00",
                        ExpenseCategory.FOOD,
                        LocalDate.of(2026, 12, 8)
                ),

                createExpense(
                        "Shopping",
                        "600.00",
                        ExpenseCategory.SHOPPING,
                        LocalDate.of(2026, 12, 12)
                ),

                createExpense(
                        "Lunch",
                        "200.00",
                        ExpenseCategory.FOOD,
                        LocalDate.of(2026, 12, 9)
                ),

                createExpense(
                        "Dinner",
                        "300.00",
                        ExpenseCategory.FOOD,
                        LocalDate.of(2026, 12, 11)
                )
        ));

        repository.flush();
    }


    // HELPER METHOD: CREATE EXPENSE ENTITY

    private Expense createExpense(
            String title,
            String amount,
            ExpenseCategory category,
            LocalDate date) {

        Expense expense = new Expense();

        expense.setTitle(title);

        expense.setAmount(new BigDecimal(amount));

        expense.setCategory(category);

        expense.setExpenseDate(date);

        expense.setDescription("Test expense");

        return expense;
    }
}