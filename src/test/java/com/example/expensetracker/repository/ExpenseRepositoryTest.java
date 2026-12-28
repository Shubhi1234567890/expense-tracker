package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.entity.User;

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

    private Long userId;
    private Long otherUserId;

    // Verify database isolation before creating any test records.
    @BeforeEach
    void setUp() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl = connection.getMetaData().getURL();

            assertTrue(
                    databaseUrl.startsWith("jdbc:h2:mem:"),
                    "Unsafe database connection: " + databaseUrl
            );
        }

        // Repository tests do not perform password authentication.
        // These dummy password values are used only in the temporary H2 database.
        User user = new User("test-user", "unused-test-password");
        User otherUser = new User("other-user", "unused-test-password");

        entityManager.persist(user);
        entityManager.persist(otherUser);
        entityManager.flush();

        userId = user.getId();
        otherUserId = otherUser.getId();
    }

    // TEST 1: CALCULATE TOTAL EXPENSES
    @Test
    void testCalculateTotalExpenses() {
        repository.saveAll(List.of(
                createExpense("Lunch", "150.00", ExpenseCategory.FOOD, LocalDate.now()),
                createExpense("Book", "450.00", ExpenseCategory.SHOPPING, LocalDate.now())
        ));
        repository.flush();

        assertAmount("600.00", repository.calculateTotalExpenses(userId));
    }

    // TEST 2: TOTAL WHEN NO EXPENSES EXIST
    @Test
    void testCalculateTotalExpensesWhenEmpty() {
        assertEquals(0L, repository.countByUserId(userId));
        assertAmount("0.00", repository.calculateTotalExpenses(userId));
    }

    // TEST 3: RETRIEVE FIRST PAGE
    @Test
    void testRetrieveFirstPage() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserId(userId, page(0, 2));

        assertEquals(2, result.getContent().size());
        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
        assertEquals(5L, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
        assertFalse(result.hasPrevious());
        assertEquals(List.of("Shopping", "Dinner"), titles(result.getContent()));
    }

    // TEST 4: RETRIEVE SECOND PAGE
    @Test
    void testRetrieveSecondPage() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserId(userId, page(1, 2));

        assertEquals(2, result.getContent().size());
        assertEquals(1, result.getNumber());
        assertEquals(5L, result.getTotalElements());
        assertTrue(result.hasPrevious());
        assertTrue(result.hasNext());
        assertEquals(List.of("Travel", "Lunch"), titles(result.getContent()));
    }

    // TEST 5: RETRIEVE LAST PAGE
    @Test
    void testRetrieveLastPage() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserId(userId, page(2, 2));

        assertEquals(1, result.getContent().size());
        assertEquals(2, result.getNumber());
        assertEquals(5L, result.getTotalElements());
        assertTrue(result.isLast());
        assertTrue(result.hasPrevious());
        assertFalse(result.hasNext());
        assertEquals(List.of("Breakfast"), titles(result.getContent()));
    }

    // TEST 6: SORT BY DATE - NEWEST FIRST
    @Test
    void testSortExpensesByDateDescending() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserId(userId, page(0, 10));

        assertEquals(
                List.of("Shopping", "Dinner", "Travel", "Lunch", "Breakfast"),
                titles(result.getContent())
        );
    }

    // TEST 7: SORT BY ID WHEN DATES ARE SAME
    @Test
    void testSortByIdWhenDatesAreSame() {
        LocalDate date = LocalDate.now();

        Expense first = repository.save(
                createExpense("First Expense", "100.00", ExpenseCategory.FOOD, date)
        );
        Expense second = repository.saveAndFlush(
                createExpense("Second Expense", "200.00", ExpenseCategory.FOOD, date)
        );

        Page<Expense> result = repository.findByUserId(userId, page(0, 10));

        assertEquals(2, result.getContent().size());
        assertTrue(second.getId() > first.getId());
        assertEquals(second.getId(), result.getContent().get(0).getId());
        assertEquals(first.getId(), result.getContent().get(1).getId());
    }

    // TEST 8: EMPTY USER PAGINATION
    @Test
    void testPaginationWhenDatabaseIsEmpty() {
        assertEquals(0L, repository.countByUserId(userId));

        Page<Expense> result = repository.findByUserId(userId, page(0, 10));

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

        Page<Expense> result = repository.findByUserId(userId, page(0, 2));

        assertEquals(2, result.getContent().size());
        assertEquals(5L, result.getTotalElements());
        assertEquals(5L, repository.countByUserId(userId));
        assertAmount("1500.00", repository.calculateTotalExpenses(userId));
    }

    // TEST 10: FILTER EXPENSES BY CATEGORY
    @Test
    void testFindByCategory() {
        createSampleExpenses();

        List<Expense> expenses =
                repository.findByUserIdAndCategory(userId, ExpenseCategory.FOOD);

        assertEquals(3, expenses.size());
        assertTrue(expenses.stream().allMatch(
                expense -> expense.getCategory() == ExpenseCategory.FOOD
        ));
    }

    // TEST 11: CATEGORY WITHOUT EXPENSES
    @Test
    void testFindByCategoryWhenEmpty() {
        createSampleExpenses();

        assertTrue(repository.findByUserIdAndCategory(
                userId, ExpenseCategory.HEALTH
        ).isEmpty());
    }

    // TEST 12: CATEGORY PAGINATION - FIRST PAGE
    @Test
    void testCategoryPaginationFirstPage() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserIdAndCategory(
                userId, ExpenseCategory.FOOD, page(0, 2)
        );

        assertEquals(2, result.getContent().size());
        assertEquals(3L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.hasNext());
        assertEquals(List.of("Dinner", "Lunch"), titles(result.getContent()));
    }

    // TEST 13: CATEGORY PAGINATION - LAST PAGE
    @Test
    void testCategoryPaginationLastPage() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserIdAndCategory(
                userId, ExpenseCategory.FOOD, page(1, 2)
        );

        assertEquals(1, result.getContent().size());
        assertEquals(3L, result.getTotalElements());
        assertTrue(result.isLast());
        assertTrue(result.hasPrevious());
        assertFalse(result.hasNext());
        assertEquals(List.of("Breakfast"), titles(result.getContent()));
    }

    // TEST 14: EMPTY CATEGORY PAGINATION
    @Test
    void testEmptyCategoryPagination() {
        createSampleExpenses();

        Page<Expense> result = repository.findByUserIdAndCategory(
                userId, ExpenseCategory.HEALTH, page(0, 10)
        );

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
    }

    // TEST 15: TOTAL EXPENSES BY CATEGORY
    @Test
    void testCalculateTotalExpensesByCategory() {
        createSampleExpenses();

        assertAmount("600.00", repository.calculateTotalExpensesByCategory(
                userId, ExpenseCategory.FOOD
        ));
    }

    // TEST 16: TOTAL FOR EMPTY CATEGORY
    @Test
    void testCalculateTotalForEmptyCategory() {
        createSampleExpenses();

        assertAmount("0.00", repository.calculateTotalExpensesByCategory(
                userId, ExpenseCategory.HEALTH
        ));
    }

    // TEST 17: COUNT TRANSACTIONS BY CATEGORY
    @Test
    void testCountByCategory() {
        createSampleExpenses();

        assertEquals(3L, repository.countByUserIdAndCategory(userId, ExpenseCategory.FOOD));
        assertEquals(1L, repository.countByUserIdAndCategory(userId, ExpenseCategory.TRAVEL));
        assertEquals(1L, repository.countByUserIdAndCategory(userId, ExpenseCategory.SHOPPING));
    }

    // TEST 18: COUNT FOR EMPTY CATEGORY
    @Test
    void testCountByEmptyCategory() {
        createSampleExpenses();

        assertEquals(0L, repository.countByUserIdAndCategory(
                userId, ExpenseCategory.HEALTH
        ));
    }

    // TEST 19: CATEGORY SUMMARY GROUPING
    @Test
    void testFindCategorySummaries() {
        createSampleExpenses();

        List<ExpenseRepository.CategorySummary> summaries =
                repository.findCategorySummaries(userId);

        assertEquals(3, summaries.size());
        List<ExpenseCategory> categories = summaries.stream()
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
                repository.findCategorySummaries(userId)
                        .stream()
                        .filter(summary -> summary.getCategory() == ExpenseCategory.FOOD)
                        .findFirst()
                        .orElseThrow();

        assertAmount("600.00", foodSummary.getTotalAmount());
        assertEquals(3L, foodSummary.getTransactionCount());
    }

    // TEST 21: CATEGORY SUMMARY SORTING
    @Test
    void testCategorySummarySorting() {
        createSampleExpenses();

        List<ExpenseRepository.CategorySummary> summaries =
                repository.findCategorySummaries(userId);

        assertEquals(3, summaries.size());
        assertEquals(ExpenseCategory.FOOD, summaries.get(0).getCategory());
        assertEquals(ExpenseCategory.SHOPPING, summaries.get(1).getCategory());
        assertEquals(ExpenseCategory.TRAVEL, summaries.get(2).getCategory());
    }

    // TEST 22: CATEGORY SUMMARY WHEN NO EXPENSES EXIST
    @Test
    void testCategorySummariesWhenEmpty() {
        assertTrue(repository.findCategorySummaries(userId).isEmpty());
    }

    // TEST 23: SAVE AND RETRIEVE EXPENSE
    @Test
    void testSaveAndRetrieveExpense() {
        LocalDate date = LocalDate.now();
        Expense saved = repository.saveAndFlush(
                createExpense("Lunch", "150.00", ExpenseCategory.FOOD, date)
        );

        Long id = saved.getId();
        assertNotNull(id);
        entityManager.clear();

        Expense retrieved = repository.findByIdAndUserId(id, userId).orElseThrow();

        assertEquals("Lunch", retrieved.getTitle());
        assertAmount("150.00", retrieved.getAmount());
        assertEquals(ExpenseCategory.FOOD, retrieved.getCategory());
        assertEquals(date, retrieved.getExpenseDate());
        assertEquals("Test expense", retrieved.getDescription());
        assertEquals(userId, retrieved.getUser().getId());
    }

    // TEST 24: CUSTOM CATEGORY PERSISTENCE
    @Test
    void testSaveCustomCategory() {
        Expense expense = createExpense(
                "Music Class", "500.00", ExpenseCategory.OTHER, LocalDate.now()
        );
        expense.setCustomCategory("Music");

        Long id = repository.saveAndFlush(expense).getId();
        entityManager.clear();

        Expense retrieved = repository.findByIdAndUserId(id, userId).orElseThrow();

        assertEquals(ExpenseCategory.OTHER, retrieved.getCategory());
        assertEquals("Music", retrieved.getCustomCategory());
    }

    // TEST 25: NULL TITLE CONSTRAINT
    @Test
    void testRejectNullTitle() {
        Expense expense = createExpense(null, "100.00", ExpenseCategory.FOOD, LocalDate.now());

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 26: NULL AMOUNT CONSTRAINT
    @Test
    void testRejectNullAmount() {
        Expense expense = createExpense("Lunch", "100.00", ExpenseCategory.FOOD, LocalDate.now());
        expense.setAmount(null);

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 27: NULL CATEGORY CONSTRAINT
    @Test
    void testRejectNullCategory() {
        Expense expense = createExpense("Lunch", "100.00", null, LocalDate.now());

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 28: NULL DATE CONSTRAINT
    @Test
    void testRejectNullExpenseDate() {
        Expense expense = createExpense("Lunch", "100.00", ExpenseCategory.FOOD, null);

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 29: TITLE LENGTH CONSTRAINT
    @Test
    void testRejectTitleExceedingMaximumLength() {
        Expense expense = createExpense("A".repeat(101), "100.00",
                ExpenseCategory.FOOD, LocalDate.now());

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 30: DESCRIPTION LENGTH CONSTRAINT
    @Test
    void testRejectDescriptionExceedingMaximumLength() {
        Expense expense = createExpense("Lunch", "100.00", ExpenseCategory.FOOD, LocalDate.now());
        expense.setDescription("A".repeat(256));

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 31: CUSTOM CATEGORY LENGTH CONSTRAINT
    @Test
    void testRejectCustomCategoryExceedingMaximumLength() {
        Expense expense = createExpense("Music Class", "500.00",
                ExpenseCategory.OTHER, LocalDate.now());
        expense.setCustomCategory("A".repeat(101));

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 32: AMOUNT PRECISION CONSTRAINT
    @Test
    void testRejectAmountExceedingPrecision() {
        Expense expense = createExpense("Expensive Purchase", "100000000.00",
                ExpenseCategory.SHOPPING, LocalDate.now());

        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(expense));
    }

    // TEST 33: AUTOMATIC VERSION INITIALIZATION
    @Test
    void testVersionInitialization() {
        Expense saved = repository.saveAndFlush(
                createExpense("Lunch", "150.00", ExpenseCategory.FOOD, LocalDate.now())
        );

        assertNotNull(saved.getVersion());
        assertEquals(0L, saved.getVersion());
    }

    // TEST 34: VERSION INCREMENT AFTER UPDATE
    @Test
    void testVersionIncrementAfterUpdate() {
        Expense saved = repository.saveAndFlush(
                createExpense("Lunch", "150.00", ExpenseCategory.FOOD, LocalDate.now())
        );

        Long id = saved.getId();
        Long oldVersion = saved.getVersion();

        saved.setTitle("Dinner");
        Expense updated = repository.saveAndFlush(saved);

        assertEquals(oldVersion + 1, updated.getVersion());
        entityManager.clear();

        Expense retrieved = repository.findByIdAndUserId(id, userId).orElseThrow();

        assertEquals("Dinner", retrieved.getTitle());
        assertEquals(oldVersion + 1, retrieved.getVersion());
        assertEquals(userId, retrieved.getUser().getId());
    }

    // TEST 35: DELETE EXPENSE
    @Test
    void testDeleteExpense() {
        Expense saved = repository.saveAndFlush(
                createExpense("Lunch", "150.00", ExpenseCategory.FOOD, LocalDate.now())
        );

        Long id = saved.getId();
        Expense owned = repository.findByIdAndUserId(id, userId).orElseThrow();
        repository.delete(owned);
        repository.flush();
        entityManager.clear();

        assertFalse(repository.existsById(id));
        assertTrue(repository.findByIdAndUserId(id, userId).isEmpty());
    }

    // NEW USER OWNERSHIP TESTS

    // TEST 36: USERS SEE ONLY THEIR OWN EXPENSE LIST
    @Test
    void testFindByUserIdIsolatesUsers() {
        createTwoUserExpenses();

        assertEquals(List.of("User lunch"), titles(repository.findByUserId(userId)));
        assertEquals(List.of("Other lunch"), titles(repository.findByUserId(otherUserId)));
    }

    // TEST 37: PAGINATION AND TOTAL ELEMENTS ARE USER-SPECIFIC
    @Test
    void testUserPaginationIsolatesUsers() {
        createTwoUserExpenses();

        Page<Expense> first = repository.findByUserId(userId, page(0, 1));
        Page<Expense> second = repository.findByUserId(otherUserId, page(0, 1));

        assertEquals(1L, first.getTotalElements());
        assertEquals(1L, second.getTotalElements());
        assertFalse(first.hasNext());
        assertFalse(second.hasNext());
        assertEquals(List.of("User lunch"), titles(first.getContent()));
        assertEquals(List.of("Other lunch"), titles(second.getContent()));
    }

    // TEST 38: ANOTHER USER'S ID DOES NOT MATCH AN EXPENSE
    @Test
    void testFindByIdAndUserIdRejectsOtherUser() {
        Expense saved = repository.saveAndFlush(
                createExpense("Private expense", "100.00", ExpenseCategory.FOOD, LocalDate.now())
        );
        Long id = saved.getId();
        entityManager.clear();

        assertTrue(repository.findByIdAndUserId(id, userId).isPresent());
        assertTrue(repository.findByIdAndUserId(id, otherUserId).isEmpty());
    }

    // TEST 39: CATEGORY FILTER AND CATEGORY PAGINATION ARE USER-SPECIFIC
    @Test
    void testCategoryFilterIsolatesUsers() {
        createTwoUserExpenses();

        assertEquals(List.of("User lunch"), titles(repository.findByUserIdAndCategory(
                userId, ExpenseCategory.FOOD
        )));
        assertEquals(List.of("Other lunch"), titles(repository.findByUserIdAndCategory(
                otherUserId, ExpenseCategory.FOOD
        )));

        Page<Expense> first = repository.findByUserIdAndCategory(
                userId, ExpenseCategory.FOOD, page(0, 10)
        );
        Page<Expense> second = repository.findByUserIdAndCategory(
                otherUserId, ExpenseCategory.FOOD, page(0, 10)
        );

        assertEquals(1L, first.getTotalElements());
        assertEquals(1L, second.getTotalElements());
        assertEquals(List.of("User lunch"), titles(first.getContent()));
        assertEquals(List.of("Other lunch"), titles(second.getContent()));
    }

    // TEST 40: TOTALS EXCLUDE OTHER USERS' EXPENSES
    @Test
    void testExpenseTotalsIsolateUsers() {
        createTwoUserExpenses();

        assertAmount("100.00", repository.calculateTotalExpenses(userId));
        assertAmount("900.00", repository.calculateTotalExpenses(otherUserId));

        assertAmount("100.00", repository.calculateTotalExpensesByCategory(
                userId, ExpenseCategory.FOOD
        ));
        assertAmount("900.00", repository.calculateTotalExpensesByCategory(
                otherUserId, ExpenseCategory.FOOD
        ));
    }

    // TEST 41: TRANSACTION COUNTS ARE USER-SPECIFIC
    @Test
    void testTransactionCountsIsolateUsers() {
        createTwoUserExpenses();

        assertEquals(1L, repository.countByUserId(userId));
        assertEquals(1L, repository.countByUserId(otherUserId));
        assertEquals(1L, repository.countByUserIdAndCategory(userId, ExpenseCategory.FOOD));
        assertEquals(1L, repository.countByUserIdAndCategory(otherUserId, ExpenseCategory.FOOD));
    }

    // TEST 42: CATEGORY SUMMARIES ARE USER-SPECIFIC
    @Test
    void testCategorySummariesIsolateUsers() {
        createTwoUserExpenses();

        List<ExpenseRepository.CategorySummary> first =
                repository.findCategorySummaries(userId);
        List<ExpenseRepository.CategorySummary> second =
                repository.findCategorySummaries(otherUserId);

        assertEquals(1, first.size());
        assertEquals(1, second.size());
        assertEquals(ExpenseCategory.FOOD, first.get(0).getCategory());
        assertEquals(ExpenseCategory.FOOD, second.get(0).getCategory());
        assertAmount("100.00", first.get(0).getTotalAmount());
        assertAmount("900.00", second.get(0).getTotalAmount());
        assertEquals(1L, first.get(0).getTransactionCount());
        assertEquals(1L, second.get(0).getTransactionCount());
    }

    // HELPER METHODS

    private Sort getExpenseSort() {
        return Sort.by("expenseDate").descending()
                .and(Sort.by("id").descending());
    }

    private PageRequest page(int number, int size) {
        return PageRequest.of(number, size, getExpenseSort());
    }

    private List<String> titles(List<Expense> expenses) {
        return expenses.stream().map(Expense::getTitle).toList();
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private void createSampleExpenses() {
        LocalDate today = LocalDate.now();

        repository.saveAll(List.of(
                createExpense("Travel", "300.00", ExpenseCategory.TRAVEL, today.minusDays(2)),
                createExpense("Breakfast", "100.00", ExpenseCategory.FOOD, today.minusDays(4)),
                createExpense("Shopping", "600.00", ExpenseCategory.SHOPPING, today),
                createExpense("Lunch", "200.00", ExpenseCategory.FOOD, today.minusDays(3)),
                createExpense("Dinner", "300.00", ExpenseCategory.FOOD, today.minusDays(1))
        ));

        repository.flush();
        entityManager.clear();
    }

    private void createTwoUserExpenses() {
        LocalDate today = LocalDate.now();

        repository.saveAll(List.of(
                createExpense("User lunch", "100.00", ExpenseCategory.FOOD, today, userId),
                createExpense("Other lunch", "900.00", ExpenseCategory.FOOD, today, otherUserId)
        ));

        repository.flush();
        entityManager.clear();
    }

    private Expense createExpense(
            String title, String amount, ExpenseCategory category, LocalDate date
    ) {
        return createExpense(title, amount, category, date, userId);
    }

    private Expense createExpense(
            String title, String amount, ExpenseCategory category, LocalDate date, Long ownerId
    ) {
        Expense expense = new Expense();

        expense.setTitle(title);
        expense.setAmount(new BigDecimal(amount));
        expense.setCategory(category);
        expense.setExpenseDate(date);
        expense.setDescription("Test expense");
        expense.setUser(entityManager.getReference(User.class, ownerId));

        return expense;
    }
}
