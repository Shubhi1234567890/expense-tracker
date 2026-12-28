package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.entity.User;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;
import org.springframework.aop.support.AopUtils;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:transactiontest;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false"
})
@ActiveProfiles("test")
class ExpenseServiceTransactionTest {

    @Autowired
    private ExpenseService service;

    @Autowired
    private ExpenseRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TransactionAttributeSource transactionAttributeSource;

    @Autowired
    private DataSource dataSource;

    private ExpenseRequestDTO request;
    private Long userId;


    // VERIFY THAT TESTS USE THE ISOLATED H2 DATABASE

    private void verifyTestDatabase() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData().getURL();

            assertTrue(
                    databaseUrl.equals("jdbc:h2:mem:transactiontest")
                    || databaseUrl.startsWith("jdbc:h2:mem:transactiontest;"),
                    "Unsafe database connection! "
                    + "Tests must only use the isolated H2 database. "
                    + "Actual database: " + databaseUrl
            );
        }
    }


    // CREATE AND AUTHENTICATE A REAL TEST USER

    @BeforeEach
    void setUp() throws SQLException {

        SecurityContextHolder.clearContext();
        userId = null;

        // Verify before performing any database writes.
        verifyTestDatabase();

        String username = "transaction-test-" + UUID.randomUUID();

        User user = new User(
                username,
                new BCryptPasswordEncoder().encode("test-password")
        );

        User savedUser = userRepository.saveAndFlush(user);
        userId = savedUser.getId();

        assertNotNull(userId);

        // Simulate a successfully authenticated session.
        // The service resolves the username using the real UserRepository.
        SecurityContext context = SecurityContextHolder.createEmptyContext();

        context.setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        savedUser.getUsername(),
                        null,
                        AuthorityUtils.createAuthorityList("ROLE_USER")
                )
        );

        SecurityContextHolder.setContext(context);

        request = new ExpenseRequestDTO();
        request.setTitle("Lunch");
        request.setAmount(new BigDecimal("150.00"));
        request.setCategory(ExpenseCategory.FOOD);
        request.setExpenseDate(LocalDate.now());
        request.setDescription("Office cafeteria");

        assertEquals(0L, repository.countByUserId(userId));
    }


    // CLEAN UP ONLY THIS TEST'S DATA

    @AfterEach
    void cleanUp() throws SQLException {

        try {
            if (userId != null) {

                // Never clean up a non-test database.
                verifyTestDatabase();

                // Delete owned expenses first to respect the foreign key.
                repository.deleteAll(repository.findByUserId(userId));
                repository.flush();

                // Delete only the user created by this test.
                userRepository.deleteById(userId);
                userRepository.flush();
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }


    // TEST 1: VERIFY SPRING PROXY

    @Test
    void shouldUseSpringManagedProxy() {

        assertTrue(AopUtils.isAopProxy(service));
    }


    // TEST 2: VERIFY ADD TRANSACTION COMMITS

    @Test
    void shouldCommitAddExpense() {

        ExpenseResponseDTO response = service.addExpense(request);

        assertNotNull(response.getId());

        Expense stored = repository.findByIdAndUserId(
                response.getId(), userId
        ).orElseThrow();

        assertEquals("Lunch", stored.getTitle());
        assertEquals(0, new BigDecimal("150.00").compareTo(stored.getAmount()));
        assertEquals(1L, repository.countByUserId(userId));
    }


    // TEST 3: VERIFY UPDATE TRANSACTION COMMITS

    @Test
    void shouldCommitUpdateExpense() {

        ExpenseResponseDTO created = service.addExpense(request);

        request.setTitle("Dinner");
        request.setAmount(new BigDecimal("300.00"));
        request.setVersion(created.getVersion());

        ExpenseResponseDTO updated = service.updateExpense(
                created.getId(), request
        );

        ExpenseResponseDTO stored = service.getExpenseById(
                created.getId()
        );

        assertEquals("Dinner", stored.getTitle());

        assertEquals(
                0,
                new BigDecimal("300.00").compareTo(stored.getAmount())
        );

        assertEquals(updated.getVersion(), stored.getVersion());

        assertTrue(repository.findByIdAndUserId(
                created.getId(), userId
        ).isPresent());

        assertEquals(1L, repository.countByUserId(userId));
    }


    // TEST 4: VERIFY DELETE TRANSACTION COMMITS

    @Test
    void shouldCommitDeleteExpense() {

        ExpenseResponseDTO created = service.addExpense(request);

        service.deleteExpense(created.getId());

        assertFalse(repository.existsById(created.getId()));
        assertEquals(0L, repository.countByUserId(userId));
    }


    // TEST 5: VERIFY TRANSACTION ROLLBACK

    @Test
    void shouldRollbackWhenExceptionOccurs() {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> transactionTemplate.executeWithoutResult(status -> {

                    assertTrue(
                            TransactionSynchronizationManager
                                    .isActualTransactionActive()
                    );

                    service.addExpense(request);
                    repository.flush();

                    assertEquals(1L, repository.countByUserId(userId));

                    throw new IllegalStateException(
                            "Simulated transaction failure"
                    );
                })
        );

        // Confirm we reached the intended simulated failure.
        assertEquals("Simulated transaction failure", exception.getMessage());

        // Inserted expense must not remain after rollback.
        assertEquals(0L, repository.countByUserId(userId));

        // The test user was committed before the failing transaction.
        assertTrue(userRepository.existsById(userId));
    }


    // TEST 6: VERIFY READ-ONLY TRANSACTION CONFIGURATION

    @Test
    void shouldConfigureReadOnlyTransactions()
            throws NoSuchMethodException {

        assertReadOnly("getAllExpenses", int.class, int.class);
        assertReadOnly("getAllExpenses", int.class, int.class, String.class);
        assertReadOnly("getExpenseById", Long.class);

        assertReadOnly("getExpensesByCategory", String.class);
        assertReadOnly("getExpensesByCategory", String.class, int.class, int.class);

        assertReadOnly("getTotalExpenses");
        assertReadOnly("getTotalExpenses", String.class);

        assertReadOnly("getTotalTransactions");
        assertReadOnly("getTotalTransactions", String.class);

        assertReadOnly("getCategorySummaries");
    }


    // TEST 7: VERIFY WRITE TRANSACTION CONFIGURATION

    @Test
    void shouldConfigureWriteTransactions()
            throws NoSuchMethodException {

        assertWriteTransaction("addExpense", ExpenseRequestDTO.class);
        assertWriteTransaction("updateExpense", Long.class, ExpenseRequestDTO.class);
        assertWriteTransaction("deleteExpense", Long.class);
    }


    // HELPER: CHECK READ-ONLY TRANSACTION

    private void assertReadOnly(
            String methodName,
            Class<?>... parameterTypes)
            throws NoSuchMethodException {

        Method method = ExpenseService.class.getMethod(
                methodName, parameterTypes
        );

        TransactionAttribute attribute =
                transactionAttributeSource.getTransactionAttribute(
                        method, ExpenseService.class
                );

        assertNotNull(attribute);
        assertTrue(attribute.isReadOnly());
    }


    // HELPER: CHECK WRITE TRANSACTION

    private void assertWriteTransaction(
            String methodName,
            Class<?>... parameterTypes)
            throws NoSuchMethodException {

        Method method = ExpenseService.class.getMethod(
                methodName, parameterTypes
        );

        TransactionAttribute attribute =
                transactionAttributeSource.getTransactionAttribute(
                        method, ExpenseService.class
                );

        assertNotNull(attribute);
        assertFalse(attribute.isReadOnly());
    }
}
