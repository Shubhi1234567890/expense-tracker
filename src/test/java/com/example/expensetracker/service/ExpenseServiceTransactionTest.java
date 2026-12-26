package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.repository.ExpenseRepository;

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

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;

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
    private PlatformTransactionManager transactionManager;

    @Autowired
    private TransactionAttributeSource transactionAttributeSource;

    @Autowired
    private DataSource dataSource;

    private ExpenseRequestDTO request;


    // VERIFY THAT TESTS USE THE ISOLATED H2 DATABASE

    private void verifyTestDatabase() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData().getURL();

            assertTrue(
                    databaseUrl.equals("jdbc:h2:mem:transactiontest")
                    || databaseUrl.startsWith(
                        "jdbc:h2:mem:transactiontest;"
                    ),
                    "Unsafe database connection! "
                    + "Tests must only use the isolated H2 database. "
                    + "Actual database: " + databaseUrl
            );
        }
    }


    @BeforeEach
    void setUp() throws SQLException {

        // Verify database before deleting records

        verifyTestDatabase();

        repository.deleteAll();

        request = new ExpenseRequestDTO();

        request.setTitle("Lunch");

        request.setAmount(new BigDecimal("150.00"));

        request.setCategory(ExpenseCategory.FOOD);

        request.setExpenseDate(LocalDate.now());

        request.setDescription("Office cafeteria");
    }


    @AfterEach
    void cleanUp() throws SQLException {

        // Verify database before cleanup

        verifyTestDatabase();

        repository.deleteAll();
    }


    // TEST 1: VERIFY SPRING PROXY

    @Test
    void shouldUseSpringManagedProxy() {

        assertTrue(AopUtils.isAopProxy(service));
    }


    // TEST 2: VERIFY ADD TRANSACTION COMMITS

    @Test
    void shouldCommitAddExpense() {

        ExpenseResponseDTO response =
                service.addExpense(request);

        assertNotNull(response.getId());

        assertTrue(
                repository.existsById(response.getId())
        );

        assertEquals(1L, repository.count());
    }


    // TEST 3: VERIFY UPDATE TRANSACTION COMMITS

    @Test
    void shouldCommitUpdateExpense() {

        ExpenseResponseDTO created =
                service.addExpense(request);

        request.setTitle("Dinner");

        request.setAmount(new BigDecimal("300.00"));

        request.setVersion(created.getVersion());

        ExpenseResponseDTO updated =
                service.updateExpense(
                        created.getId(), request
                );

        ExpenseResponseDTO stored =
                service.getExpenseById(created.getId());

        assertEquals("Dinner", stored.getTitle());

        assertEquals(
                0,
                new BigDecimal("300.00")
                        .compareTo(stored.getAmount())
        );

        assertEquals(
                updated.getVersion(),
                stored.getVersion()
        );
    }


    // TEST 4: VERIFY DELETE TRANSACTION COMMITS

    @Test
    void shouldCommitDeleteExpense() {

        ExpenseResponseDTO created =
                service.addExpense(request);

        service.deleteExpense(created.getId());

        assertFalse(
                repository.existsById(created.getId())
        );

        assertEquals(0L, repository.count());
    }


    // TEST 5: VERIFY TRANSACTION ROLLBACK

    @Test
    void shouldRollbackWhenExceptionOccurs() {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        assertThrows(
                IllegalStateException.class,
                () -> transactionTemplate.executeWithoutResult(
                    status -> {

                        assertTrue(
                            TransactionSynchronizationManager
                                .isActualTransactionActive()
                        );

                        service.addExpense(request);

                        repository.flush();

                        assertEquals(1L, repository.count());

                        throw new IllegalStateException(
                                "Simulated transaction failure"
                        );
                    }
                )
        );

        // Inserted expense must not remain in database

        assertEquals(0L, repository.count());
    }


    // TEST 6: VERIFY READ-ONLY TRANSACTION CONFIGURATION

    @Test
    void shouldConfigureReadOnlyTransactions()
            throws NoSuchMethodException {

        assertReadOnly(
                "getAllExpenses",
                int.class,
                int.class
        );

        assertReadOnly(
                "getExpenseById",
                Long.class
        );

        assertReadOnly(
                "getExpensesByCategory",
                String.class
        );

        assertReadOnly("getTotalExpenses");

        assertReadOnly("getTotalTransactions");
    }


    // TEST 7: VERIFY WRITE TRANSACTION CONFIGURATION

    @Test
    void shouldConfigureWriteTransactions()
            throws NoSuchMethodException {

        assertWriteTransaction(
                "addExpense",
                ExpenseRequestDTO.class
        );

        assertWriteTransaction(
                "updateExpense",
                Long.class,
                ExpenseRequestDTO.class
        );

        assertWriteTransaction(
                "deleteExpense",
                Long.class
        );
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
                transactionAttributeSource
                    .getTransactionAttribute(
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
                transactionAttributeSource
                    .getTransactionAttribute(
                        method, ExpenseService.class
                    );

        assertNotNull(attribute);

        assertFalse(attribute.isReadOnly());
    }
}