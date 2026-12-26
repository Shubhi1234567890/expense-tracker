package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository repository;

    private ExpenseMapper mapper;

    private ExpenseService service;

    private Expense expense;

    private ExpenseRequestDTO request;


    @BeforeEach
    void setUp() {

        mapper = new ExpenseMapper();

        service = new ExpenseService(repository, mapper);

        // Create sample entity

        expense = new Expense();

        expense.setId(1L);
        expense.setTitle("Lunch");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setCategory(ExpenseCategory.FOOD);
        expense.setExpenseDate(LocalDate.of(2026, 12, 8));
        expense.setDescription("Office cafeteria");

        // Simulate Hibernate-managed version
        ReflectionTestUtils.setField(
                expense, "version", 0L
        );


        // Create sample request DTO

        request = new ExpenseRequestDTO();

        request.setTitle("Lunch");
        request.setAmount(new BigDecimal("150.00"));
        request.setCategory(ExpenseCategory.FOOD);
        request.setExpenseDate(LocalDate.of(2026, 12, 8));
        request.setDescription("Office cafeteria");
    }


    // TEST 1: ADD EXPENSE

    @Test
    void testAddExpense() {

        when(repository.save(any(Expense.class)))
                .thenAnswer(invocation -> {

                    Expense savedExpense =
                            invocation.getArgument(0);

                    savedExpense.setId(1L);

                    ReflectionTestUtils.setField(
                            savedExpense, "version", 0L
                    );

                    return savedExpense;
                });

        ExpenseResponseDTO response =
                service.addExpense(request);

        assertNotNull(response);

        assertEquals(1L, response.getId());

        assertEquals("Lunch", response.getTitle());

        assertEquals(
                new BigDecimal("150.00"),
                response.getAmount()
        );

        assertEquals(
                ExpenseCategory.FOOD,
                response.getCategory()
        );

        assertEquals(0L, response.getVersion());

        verify(repository).save(any(Expense.class));
    }


    // TEST 2: GET ALL EXPENSES

    @Test
    void testGetAllExpenses() {

        when(repository.findAll())
                .thenReturn(List.of(expense));

        List<ExpenseResponseDTO> expenses =
                service.getAllExpenses();

        assertEquals(1, expenses.size());

        assertEquals(
                "Lunch",
                expenses.get(0).getTitle()
        );

        verify(repository).findAll();
    }


    // TEST 3: GET EXPENSE BY ID

    @Test
    void testGetExpenseById() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        ExpenseResponseDTO response =
                service.getExpenseById(1L);

        assertEquals(1L, response.getId());

        assertEquals("Lunch", response.getTitle());

        assertEquals(
                new BigDecimal("150.00"),
                response.getAmount()
        );

        assertEquals(0L, response.getVersion());

        verify(repository).findById(1L);
    }


    // TEST 4: EXPENSE NOT FOUND

    @Test
    void testGetExpenseByIdNotFound() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.getExpenseById(999L)
        );

        verify(repository).findById(999L);
    }


    // TEST 5: UPDATE EXPENSE WITH VALID VERSION

    @Test
    void testUpdateExpense() {

        request.setTitle("Dinner");

        request.setAmount(new BigDecimal("300.00"));

        request.setVersion(0L);

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        when(repository.saveAndFlush(any(Expense.class)))
                .thenAnswer(invocation -> {

                    Expense updatedExpense =
                            invocation.getArgument(0);

                    // Simulate Hibernate version increment
                    ReflectionTestUtils.setField(
                            updatedExpense, "version", 1L
                    );

                    return updatedExpense;
                });

        ExpenseResponseDTO response =
                service.updateExpense(1L, request);

        assertEquals(1L, response.getId());

        assertEquals("Dinner", response.getTitle());

        assertEquals(
                new BigDecimal("300.00"),
                response.getAmount()
        );

        assertEquals(1L, response.getVersion());

        verify(repository).findById(1L);

        verify(repository).saveAndFlush(expense);
    }


    // TEST 6: DELETE EXPENSE

    @Test
    void testDeleteExpense() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        service.deleteExpense(1L);

        verify(repository).findById(1L);

        verify(repository).delete(expense);
    }


    // TEST 7: FILTER BY CATEGORY

    @Test
    void testGetExpensesByCategory() {

        when(repository.findByCategory(ExpenseCategory.FOOD))
                .thenReturn(List.of(expense));

        List<ExpenseResponseDTO> expenses =
                service.getExpensesByCategory("FOOD");

        assertEquals(1, expenses.size());

        assertEquals(
                ExpenseCategory.FOOD,
                expenses.get(0).getCategory()
        );

        verify(repository)
                .findByCategory(ExpenseCategory.FOOD);
    }


    // TEST 8: CALCULATE TOTAL EXPENSES

    @Test
    void testGetTotalExpenses() {

        BigDecimal expectedTotal =
                new BigDecimal("600.00");

        when(repository.calculateTotalExpenses())
                .thenReturn(expectedTotal);

        BigDecimal total =
                service.getTotalExpenses();

        assertEquals(expectedTotal, total);

        verify(repository, times(1))
                .calculateTotalExpenses();

        verify(repository, never()).findAll();
    }


    // TEST 9: TOTAL WITH NO EXPENSES

    @Test
    void testGetTotalExpensesWhenEmpty() {

        when(repository.calculateTotalExpenses())
                .thenReturn(BigDecimal.ZERO);

        BigDecimal total =
                service.getTotalExpenses();

        assertEquals(BigDecimal.ZERO, total);

        verify(repository, times(1))
                .calculateTotalExpenses();

        verify(repository, never()).findAll();
    }


    // TEST 10: UPDATE WITH OUTDATED VERSION

    @Test
    void testUpdateExpenseWithOutdatedVersion() {

        // Database version is 1
        ReflectionTestUtils.setField(
                expense, "version", 1L
        );

        // User submits old version
        request.setVersion(0L);

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        assertThrows(
                ConcurrentExpenseUpdateException.class,
                () -> service.updateExpense(1L, request)
        );

        verify(repository).findById(1L);

        verify(repository, never())
                .saveAndFlush(any(Expense.class));
    }


    // TEST 11: UPDATE WITHOUT VERSION

    @Test
    void testUpdateExpenseWithoutVersion() {

        request.setVersion(null);

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        IllegalArgumentException exception =
                assertThrows(
                    IllegalArgumentException.class,
                    () -> service.updateExpense(1L, request)
                );

        assertEquals(
                "Expense version is required for updating",
                exception.getMessage()
        );

        verify(repository, never())
                .saveAndFlush(any(Expense.class));
    }


    // TEST 12: UPDATE NONEXISTENT EXPENSE

    @Test
    void testUpdateExpenseNotFound() {

        request.setVersion(0L);

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.updateExpense(999L, request)
        );

        verify(repository).findById(999L);

        verify(repository, never())
                .saveAndFlush(any(Expense.class));
    }


    // TEST 13: DELETE NONEXISTENT EXPENSE

    @Test
    void testDeleteExpenseNotFound() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.deleteExpense(999L)
        );

        verify(repository).findById(999L);

        verify(repository, never())
                .delete(any(Expense.class));
    }
}