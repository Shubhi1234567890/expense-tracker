package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.EmbeddedDatabaseConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import jakarta.persistence.EntityManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.ANY,
        connection = EmbeddedDatabaseConnection.H2
)
class ExpenseRepositoryTest {

    @Autowired
    private ExpenseRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;


    // VERIFY TEST DATABASE SAFETY

    @BeforeEach
    void verifyTestDatabase() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData().getURL();

            assertTrue(
                    databaseUrl.startsWith("jdbc:h2:mem:"),
                    "Unsafe database connection: " + databaseUrl
            );
        }
    }


    // TEST 1: CALCULATE TOTAL EXPENSES

    @Test
    void testCalculateTotalExpenses() {

        repository.saveAll(List.of(
                createExpense(
                        "Lunch",
                        "150.00",
                        ExpenseCategory.FOOD,
                        LocalDate.now()
                ),
                createExpense(
                        "Book",
                        "450.00",
                        ExpenseCategory.SHOPPING,
                        LocalDate.now()
                )
        ));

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

        assertEquals(0L, repository.count());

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
                0, 2, getExpenseSort()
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
                1, 2, getExpenseSort()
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
                2, 2, getExpenseSort()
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


    // TEST 6: SORT BY DATE - NEWEST FIRST

    @Test
    void testSortExpensesByDateDescending() {

        createSampleExpenses();

        Pageable pageable = PageRequest.of(
                0, 10, getExpenseSort()
        );

        Page<Expense> result =
                repository.findAll(pageable);

        List<String> actualTitles =
                result.getContent()
                        .stream()
                        .map(Expense::getTitle)
                        .toList();

        assertEquals(
                List.of(
                        "Shopping",
                        "Dinner",
                        "Travel",
                        "Lunch",
                        "Breakfast"
                ),
                actualTitles
        );
    }


    // TEST 7: SORT BY ID WHEN DATES ARE SAME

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

        Page<Expense> result = repository.findAll(
                PageRequest.of(0, 10, getExpenseSort())
        );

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


    // TEST 8: EMPTY DATABASE PAGINATION

    @Test
    void testPaginationWhenDatabaseIsEmpty() {

        assertEquals(0L, repository.count());

        Page<Expense> result = repository.findAll(
                PageRequest.of(0, 10, getExpenseSort())
        );

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());

        assertFalse(result.hasNext());
        assertFalse(result.hasPrevious());
    }


    // TEST 9: TOTAL EXPENSES WITH PAGINATION

    @Test
    void testTotalExpensesWithPagination() {

        createSampleExpenses();

        Page<Expense> result = repository.findAll(
                PageRequest.of(0, 2, getExpenseSort())
        );

        BigDecimal total =
                repository.calculateTotalExpenses();

        assertEquals(2, result.getContent().size());
        assertEquals(5L, result.getTotalElements());
        assertEquals(5L, repository.count());

        assertEquals(
                0,
                new BigDecimal("1500.00").compareTo(total)
        );
    }


    // TEST 10: FILTER EXPENSES BY CATEGORY

    @Test
    void testFindByCategory() {

        createSampleExpenses();

        List<Expense> expenses =
                repository.findByCategory(
                        ExpenseCategory.FOOD
                );

        assertEquals(3, expenses.size());

        assertTrue(
                expenses.stream().allMatch(
                        expense -> expense.getCategory()
                                == ExpenseCategory.FOOD
                )
        );
    }


    // TEST 11: CATEGORY WITHOUT EXPENSES

    @Test
    void testFindByCategoryWhenEmpty() {

        createSampleExpenses();

        List<Expense> expenses =
                repository.findByCategory(
                        ExpenseCategory.HEALTH
                );

        assertTrue(expenses.isEmpty());
    }


    // TEST 12: CATEGORY PAGINATION - FIRST PAGE

    @Test
    void testCategoryPaginationFirstPage() {

        createSampleExpenses();

        Page<Expense> result =
                repository.findByCategory(
                        ExpenseCategory.FOOD,
                        PageRequest.of(0, 2, getExpenseSort())
                );

        assertEquals(2, result.getContent().size());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());

        assertTrue(result.hasNext());

        assertEquals(
                "Dinner",
                result.getContent().get(0).getTitle()
        );

        assertEquals(
                "Lunch",
                result.getContent().get(1).getTitle()
        );
    }


    // TEST 13: CATEGORY PAGINATION - LAST PAGE

    @Test
    void testCategoryPaginationLastPage() {

        createSampleExpenses();

        Page<Expense> result =
                repository.findByCategory(
                        ExpenseCategory.FOOD,
                        PageRequest.of(1, 2, getExpenseSort())
                );

        assertEquals(1, result.getContent().size());
        assertEquals(3L, result.getTotalElements());

        assertTrue(result.isLast());
        assertTrue(result.hasPrevious());
        assertFalse(result.hasNext());

        assertEquals(
                "Breakfast",
                result.getContent().get(0).getTitle()
        );
    }


    // TEST 14: EMPTY CATEGORY PAGINATION

    @Test
    void testEmptyCategoryPagination() {

        createSampleExpenses();

        Page<Expense> result =
                repository.findByCategory(
                        ExpenseCategory.HEALTH,
                        PageRequest.of(0, 10, getExpenseSort())
                );

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
    }


    // TEST 15: TOTAL EXPENSES BY CATEGORY

    @Test
    void testCalculateTotalExpensesByCategory() {

        createSampleExpenses();

        BigDecimal total =
                repository.calculateTotalExpensesByCategory(
                        ExpenseCategory.FOOD
                );

        assertNotNull(total);

        assertEquals(
                0,
                new BigDecimal("600.00").compareTo(total)
        );
    }


    // TEST 16: TOTAL FOR EMPTY CATEGORY

    @Test
    void testCalculateTotalForEmptyCategory() {

        createSampleExpenses();

        BigDecimal total =
                repository.calculateTotalExpensesByCategory(
                        ExpenseCategory.HEALTH
                );

        assertNotNull(total);

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(total)
        );
    }


    // TEST 17: COUNT TRANSACTIONS BY CATEGORY

    @Test
    void testCountByCategory() {

        createSampleExpenses();

        assertEquals(
                3L,
                repository.countByCategory(ExpenseCategory.FOOD)
        );

        assertEquals(
                1L,
                repository.countByCategory(ExpenseCategory.TRAVEL)
        );

        assertEquals(
                1L,
                repository.countByCategory(ExpenseCategory.SHOPPING)
        );
    }


    // TEST 18: COUNT FOR EMPTY CATEGORY

    @Test
    void testCountByEmptyCategory() {

        createSampleExpenses();

        assertEquals(
                0L,
                repository.countByCategory(ExpenseCategory.HEALTH)
        );
    }


    // TEST 19: CATEGORY SUMMARY GROUPING

    @Test
    void testFindCategorySummaries() {

        createSampleExpenses();

        List<ExpenseRepository.CategorySummary> summaries =
                repository.findCategorySummaries();

        assertEquals(3, summaries.size());

        List<ExpenseCategory> categories =
                summaries.stream()
                        .map(ExpenseRepository.CategorySummary::getCategory)
                        .toList();

        assertTrue(categories.contains(ExpenseCategory.FOOD));
        assertTrue(categories.contains(ExpenseCategory.SHOPPING));
        assertTrue(categories.contains(ExpenseCategory.TRAVEL));
    }


    // TEST 20: CATEGORY SUMMARY AMOUNT AND COUNT

    @Test
    void testCategorySummaryAmountAndCount() {

        createSampleExpenses();

        ExpenseRepository.CategorySummary foodSummary =
                repository.findCategorySummaries()
                        .stream()
                        .filter(summary ->
                                summary.getCategory()
                                        == ExpenseCategory.FOOD)
                        .findFirst()
                        .orElseThrow();

        assertEquals(
                0,
                new BigDecimal("600.00")
                        .compareTo(foodSummary.getTotalAmount())
        );

        assertEquals(
                3L,
                foodSummary.getTransactionCount()
        );
    }


    // TEST 21: CATEGORY SUMMARY SORTING

    @Test
    void testCategorySummarySorting() {

        createSampleExpenses();

        List<ExpenseRepository.CategorySummary> summaries =
                repository.findCategorySummaries();

        assertEquals(3, summaries.size());

        assertEquals(
                ExpenseCategory.FOOD,
                summaries.get(0).getCategory()
        );

        assertEquals(
                ExpenseCategory.SHOPPING,
                summaries.get(1).getCategory()
        );

        assertEquals(
                ExpenseCategory.TRAVEL,
                summaries.get(2).getCategory()
        );
    }


    // TEST 22: CATEGORY SUMMARY WHEN DATABASE IS EMPTY

    @Test
    void testCategorySummariesWhenEmpty() {

        assertTrue(
                repository.findCategorySummaries().isEmpty()
        );
    }


    // TEST 23: SAVE AND RETRIEVE EXPENSE

    @Test
    void testSaveAndRetrieveExpense() {

        Expense expense = createExpense(
                "Lunch",
                "150.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        Expense savedExpense =
                repository.saveAndFlush(expense);

        Long id = savedExpense.getId();

        assertNotNull(id);

        entityManager.clear();

        Expense retrievedExpense =
                repository.findById(id).orElseThrow();

        assertEquals("Lunch", retrievedExpense.getTitle());

        assertEquals(
                0,
                new BigDecimal("150.00")
                        .compareTo(retrievedExpense.getAmount())
        );

        assertEquals(
                ExpenseCategory.FOOD,
                retrievedExpense.getCategory()
        );

        assertEquals(
                expense.getExpenseDate(),
                retrievedExpense.getExpenseDate()
        );

        assertEquals(
                "Test expense",
                retrievedExpense.getDescription()
        );
    }


    // TEST 24: CUSTOM CATEGORY PERSISTENCE

    @Test
    void testSaveCustomCategory() {

        Expense expense = createExpense(
                "Music Class",
                "500.00",
                ExpenseCategory.OTHER,
                LocalDate.now()
        );

        expense.setCustomCategory("Music");

        Expense savedExpense =
                repository.saveAndFlush(expense);

        Long id = savedExpense.getId();

        entityManager.clear();

        Expense retrievedExpense =
                repository.findById(id).orElseThrow();

        assertEquals(
                ExpenseCategory.OTHER,
                retrievedExpense.getCategory()
        );

        assertEquals(
                "Music",
                retrievedExpense.getCustomCategory()
        );
    }


    // TEST 25: NULL TITLE CONSTRAINT

    @Test
    void testRejectNullTitle() {

        Expense expense = createExpense(
                null,
                "100.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 26: NULL AMOUNT CONSTRAINT

    @Test
    void testRejectNullAmount() {

        Expense expense = createExpense(
                "Lunch",
                "100.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        expense.setAmount(null);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 27: NULL CATEGORY CONSTRAINT

    @Test
    void testRejectNullCategory() {

        Expense expense = createExpense(
                "Lunch",
                "100.00",
                null,
                LocalDate.now()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 28: NULL EXPENSE DATE CONSTRAINT

    @Test
    void testRejectNullExpenseDate() {

        Expense expense = createExpense(
                "Lunch",
                "100.00",
                ExpenseCategory.FOOD,
                null
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 29: TITLE LENGTH CONSTRAINT

    @Test
    void testRejectTitleExceedingMaximumLength() {

        Expense expense = createExpense(
                "A".repeat(101),
                "100.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 30: DESCRIPTION LENGTH CONSTRAINT

    @Test
    void testRejectDescriptionExceedingMaximumLength() {

        Expense expense = createExpense(
                "Lunch",
                "100.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        expense.setDescription("A".repeat(256));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 31: CUSTOM CATEGORY LENGTH CONSTRAINT

    @Test
    void testRejectCustomCategoryExceedingMaximumLength() {

        Expense expense = createExpense(
                "Music Class",
                "500.00",
                ExpenseCategory.OTHER,
                LocalDate.now()
        );

        expense.setCustomCategory("A".repeat(101));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 32: AMOUNT PRECISION CONSTRAINT

    @Test
    void testRejectAmountExceedingPrecision() {

        Expense expense = createExpense(
                "Expensive Purchase",
                "100000000.00",
                ExpenseCategory.SHOPPING,
                LocalDate.now()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(expense)
        );
    }


    // TEST 33: AUTOMATIC VERSION INITIALIZATION

    @Test
    void testVersionInitialization() {

        Expense expense = createExpense(
                "Lunch",
                "150.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        Expense savedExpense =
                repository.saveAndFlush(expense);

        assertNotNull(savedExpense.getVersion());

        assertEquals(
                0L,
                savedExpense.getVersion()
        );
    }


    // TEST 34: VERSION INCREMENT AFTER UPDATE

    @Test
    void testVersionIncrementAfterUpdate() {

        Expense expense = createExpense(
                "Lunch",
                "150.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        Expense savedExpense =
                repository.saveAndFlush(expense);

        Long oldVersion = savedExpense.getVersion();

        savedExpense.setTitle("Dinner");

        Expense updatedExpense =
                repository.saveAndFlush(savedExpense);

        assertEquals(
                oldVersion + 1,
                updatedExpense.getVersion()
        );

        entityManager.clear();

        Expense retrievedExpense =
                repository.findById(
                        updatedExpense.getId()
                ).orElseThrow();

        assertEquals(
                "Dinner",
                retrievedExpense.getTitle()
        );

        assertEquals(
                oldVersion + 1,
                retrievedExpense.getVersion()
        );
    }


    // TEST 35: DELETE EXPENSE

    @Test
    void testDeleteExpense() {

        Expense expense = createExpense(
                "Lunch",
                "150.00",
                ExpenseCategory.FOOD,
                LocalDate.now()
        );

        Expense savedExpense =
                repository.saveAndFlush(expense);

        Long id = savedExpense.getId();

        repository.deleteById(id);

        repository.flush();

        entityManager.clear();

        assertFalse(repository.existsById(id));

        assertTrue(repository.findById(id).isEmpty());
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

        entityManager.clear();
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