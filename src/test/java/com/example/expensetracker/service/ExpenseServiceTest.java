package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;
import com.example.expensetracker.exception.InvalidExpenseException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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


    // TEST 2: GET ALL EXPENSES WITH PAGINATION

    @Test
    void testGetAllExpenses() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by("expenseDate").descending()
                    .and(Sort.by("id").descending())
        );

        Page<Expense> expensePage =
                new PageImpl<>(
                        List.of(expense),
                        pageable,
                        1
                );

        when(repository.findAll(pageable))
                .thenReturn(expensePage);

        Page<ExpenseResponseDTO> result =
                service.getAllExpenses(0, 10);

        assertEquals(1, result.getContent().size());

        assertEquals(
                "Lunch",
                result.getContent().get(0).getTitle()
        );

        assertEquals(0, result.getNumber());

        assertEquals(10, result.getSize());

        assertEquals(1L, result.getTotalElements());

        assertEquals(1, result.getTotalPages());

        verify(repository).findAll(pageable);

        verify(repository, never()).findAll();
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

        verify(repository, never())
                .findAll(any(Pageable.class));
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

        verify(repository, never())
                .findAll(any(Pageable.class));
    }


    // TEST 10: UPDATE WITH OUTDATED VERSION

    @Test
    void testUpdateExpenseWithOutdatedVersion() {

        ReflectionTestUtils.setField(
                expense, "version", 1L
        );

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

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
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


    // TEST 14: MISSING CATEGORY

    @Test
    void testAddExpenseWithoutCategory() {

        request.setCategory(null);

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.addExpense(request)
                );

        assertEquals(
                "Category is required",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 15: MISSING CUSTOM CATEGORY

    @Test
    void testAddExpenseWithoutCustomCategory() {

        request.setCategory(ExpenseCategory.OTHER);

        request.setCustomCategory(null);

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.addExpense(request)
                );

        assertEquals(
                "Custom category is required",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 16: CUSTOM CATEGORY EXCEEDS MAXIMUM LENGTH

    @Test
    void testAddExpenseWithLongCustomCategory() {

        request.setCategory(ExpenseCategory.OTHER);

        request.setCustomCategory("A".repeat(51));

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.addExpense(request)
                );

        assertEquals(
                "Custom category cannot exceed 50 characters",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 17: INVALID CUSTOM CATEGORY

    @Test
    void testAddExpenseWithInvalidCustomCategory() {

        request.setCategory(ExpenseCategory.OTHER);

        request.setCustomCategory("Travel123");

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.addExpense(request)
                );

        assertEquals(
                "Custom category must contain only letters and spaces",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 18: INVALID CATEGORY FILTER

    @Test
    void testGetExpensesByInvalidCategory() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getExpensesByCategory("INVALID")
                );

        assertEquals(
                "Invalid expense category",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 19: NULL CATEGORY FILTER

    @Test
    void testGetExpensesByNullCategory() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getExpensesByCategory(null)
                );

        assertEquals(
                "Category is required",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 20: BLANK CATEGORY FILTER

    @Test
    void testGetExpensesByBlankCategory() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getExpensesByCategory("   ")
                );

        assertEquals(
                "Category is required",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 21: CATEGORY NORMALIZATION

    @Test
    void testGetExpensesByLowercaseCategory() {

        when(repository.findByCategory(ExpenseCategory.FOOD))
                .thenReturn(List.of(expense));

        List<ExpenseResponseDTO> expenses =
                service.getExpensesByCategory("  food  ");

        assertEquals(1, expenses.size());

        assertEquals(
                ExpenseCategory.FOOD,
                expenses.get(0).getCategory()
        );

        verify(repository)
                .findByCategory(ExpenseCategory.FOOD);
    }


    // TEST 22: VERIFY PAGINATION PARAMETERS

    @Test
    void testPaginationParameters() {

        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(invocation -> {

                    Pageable pageable =
                            invocation.getArgument(0);

                    return new PageImpl<>(
                            List.of(expense),
                            pageable,
                            21
                    );
                });

        Page<ExpenseResponseDTO> result =
                service.getAllExpenses(2, 10);

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(repository).findAll(captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(2, pageable.getPageNumber());

        assertEquals(10, pageable.getPageSize());

        assertEquals(20L, pageable.getOffset());

        assertEquals(21L, result.getTotalElements());

        assertEquals(3, result.getTotalPages());

        assertTrue(result.hasPrevious());

        assertFalse(result.hasNext());
    }


    // TEST 23: VERIFY NEWEST-FIRST SORTING

    @Test
    void testExpenseSorting() {

        when(repository.findAll(any(Pageable.class)))
                .thenAnswer(invocation -> {

                    Pageable pageable =
                            invocation.getArgument(0);

                    return Page.empty(pageable);
                });

        service.getAllExpenses(0, 10);

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(repository).findAll(captor.capture());

        Sort sort = captor.getValue().getSort();

        Sort expectedSort =
                Sort.by("expenseDate").descending()
                    .and(Sort.by("id").descending());

        assertEquals(expectedSort, sort);
    }


    // TEST 24: NEGATIVE PAGE NUMBER

    @Test
    void testNegativePageNumber() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getAllExpenses(-1, 10)
                );

        assertEquals(
                "Page number cannot be negative",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 25: ZERO PAGE SIZE

    @Test
    void testZeroPageSize() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getAllExpenses(0, 0)
                );

        assertEquals(
                "Page size must be between 1 and 100",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 26: NEGATIVE PAGE SIZE

    @Test
    void testNegativePageSize() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getAllExpenses(0, -5)
                );

        assertEquals(
                "Page size must be between 1 and 100",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 27: PAGE SIZE EXCEEDS MAXIMUM LIMIT

    @Test
    void testPageSizeExceedsMaximum() {

        InvalidExpenseException exception =
                assertThrows(
                    InvalidExpenseException.class,
                    () -> service.getAllExpenses(0, 101)
                );

        assertEquals(
                "Page size must be between 1 and 100",
                exception.getMessage()
        );

        verifyNoInteractions(repository);
    }


    // TEST 28: EMPTY EXPENSE PAGE

    @Test
    void testEmptyExpensePage() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by("expenseDate").descending()
                    .and(Sort.by("id").descending())
        );

        when(repository.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        Page<ExpenseResponseDTO> result =
                service.getAllExpenses(0, 10);

        assertTrue(result.isEmpty());

        assertEquals(0L, result.getTotalElements());

        assertEquals(0, result.getTotalPages());

        assertFalse(result.hasNext());

        assertFalse(result.hasPrevious());

        verify(repository).findAll(pageable);
    }


    // TEST 29: MAXIMUM VALID PAGE SIZE

    @Test
    void testMaximumValidPageSize() {

        Pageable pageable = PageRequest.of(
                0,
                100,
                Sort.by("expenseDate").descending()
                    .and(Sort.by("id").descending())
        );

        when(repository.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        Page<ExpenseResponseDTO> result =
                service.getAllExpenses(0, 100);

        assertEquals(100, result.getSize());

        verify(repository).findAll(pageable);
    }


    // TEST 30: TOTAL TRANSACTIONS

    @Test
    void testGetTotalTransactions() {

        when(repository.count())
                .thenReturn(45L);

        long total = service.getTotalTransactions();

        assertEquals(45L, total);

        verify(repository).count();

        verify(repository, never()).findAll();

        verify(repository, never())
                .findAll(any(Pageable.class));
    }


    // TEST 31: TOTAL TRANSACTIONS WHEN EMPTY

    @Test
    void testGetTotalTransactionsWhenEmpty() {

        when(repository.count())
                .thenReturn(0L);

        long total = service.getTotalTransactions();

        assertEquals(0L, total);

        verify(repository).count();

        verify(repository, never()).findAll();

        verify(repository, never())
                .findAll(any(Pageable.class));
    }
}