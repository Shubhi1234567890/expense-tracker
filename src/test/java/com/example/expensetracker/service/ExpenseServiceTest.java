package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

        // Arrange

        when(repository.save(any(Expense.class)))
                .thenAnswer(invocation -> {

                    Expense savedExpense =
                            invocation.getArgument(0);

                    savedExpense.setId(1L);

                    return savedExpense;
                });


        // Act

        ExpenseResponseDTO response =
                service.addExpense(request);


        // Assert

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

        verify(repository).save(any(Expense.class));
    }


    // TEST 2: GET ALL EXPENSES

    @Test
    void testGetAllExpenses() {

        // Arrange

        when(repository.findAll())
                .thenReturn(List.of(expense));


        // Act

        List<ExpenseResponseDTO> expenses =
                service.getAllExpenses();


        // Assert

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

        // Arrange

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));


        // Act

        ExpenseResponseDTO response =
                service.getExpenseById(1L);


        // Assert

        assertEquals(1L, response.getId());

        assertEquals("Lunch", response.getTitle());

        assertEquals(
                new BigDecimal("150.00"),
                response.getAmount()
        );

        verify(repository).findById(1L);
    }


    // TEST 4: EXPENSE NOT FOUND

    @Test
    void testGetExpenseByIdNotFound() {

        // Arrange

        when(repository.findById(999L))
                .thenReturn(Optional.empty());


        // Act and Assert

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.getExpenseById(999L)
        );

        verify(repository).findById(999L);
    }


    // TEST 5: UPDATE EXPENSE

    @Test
    void testUpdateExpense() {

        // Arrange

        request.setTitle("Dinner");

        request.setAmount(new BigDecimal("300.00"));

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));

        when(repository.save(any(Expense.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );


        // Act

        ExpenseResponseDTO response =
                service.updateExpense(1L, request);


        // Assert

        assertEquals(1L, response.getId());

        assertEquals("Dinner", response.getTitle());

        assertEquals(
                new BigDecimal("300.00"),
                response.getAmount()
        );

        verify(repository).findById(1L);

        verify(repository).save(expense);
    }


    // TEST 6: DELETE EXPENSE

    @Test
    void testDeleteExpense() {

        // Arrange

        when(repository.findById(1L))
                .thenReturn(Optional.of(expense));


        // Act

        service.deleteExpense(1L);


        // Assert

        verify(repository).findById(1L);

        verify(repository).delete(expense);
    }


    // TEST 7: FILTER BY CATEGORY

    @Test
    void testGetExpensesByCategory() {

        // Arrange

        when(repository.findByCategory(ExpenseCategory.FOOD))
                .thenReturn(List.of(expense));


        // Act

        List<ExpenseResponseDTO> expenses =
                service.getExpensesByCategory("FOOD");


        // Assert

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

        // Arrange

        BigDecimal expectedTotal =
                new BigDecimal("600.00");

        when(repository.calculateTotalExpenses())
                .thenReturn(expectedTotal);


        // Act

        BigDecimal total =
                service.getTotalExpenses();


        // Assert

        assertEquals(expectedTotal, total);

        verify(repository, times(1))
                .calculateTotalExpenses();

        verify(repository, never()).findAll();
    }


    // TEST 9: TOTAL WITH NO EXPENSES

    @Test
    void testGetTotalExpensesWhenEmpty() {

        // Arrange

        when(repository.calculateTotalExpenses())
                .thenReturn(BigDecimal.ZERO);


        // Act

        BigDecimal total =
                service.getTotalExpenses();


        // Assert

        assertEquals(BigDecimal.ZERO, total);

        verify(repository, times(1))
                .calculateTotalExpenses();

        verify(repository, never()).findAll();
    }


    // TEST 10: NEGATIVE AMOUNT

    @Test
    void testAddExpenseWithNegativeAmount() {

        // Arrange

        request.setAmount(new BigDecimal("-100.00"));


        // Act and Assert

        assertThrows(
                IllegalArgumentException.class,
                () -> service.addExpense(request)
        );

        verifyNoInteractions(repository);
    }


    // TEST 11: ZERO AMOUNT

    @Test
    void testAddExpenseWithZeroAmount() {

        // Arrange

        request.setAmount(BigDecimal.ZERO);


        // Act and Assert

        assertThrows(
                IllegalArgumentException.class,
                () -> service.addExpense(request)
        );

        verifyNoInteractions(repository);
    }


    // TEST 12: UPDATE NONEXISTENT EXPENSE

    @Test
    void testUpdateExpenseNotFound() {

        // Arrange

        when(repository.findById(999L))
                .thenReturn(Optional.empty());


        // Act and Assert

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.updateExpense(999L, request)
        );

        verify(repository).findById(999L);

        verify(repository, never())
                .save(any(Expense.class));
    }


    // TEST 13: DELETE NONEXISTENT EXPENSE

    @Test
    void testDeleteExpenseNotFound() {

        // Arrange

        when(repository.findById(999L))
                .thenReturn(Optional.empty());


        // Act and Assert

        assertThrows(
                ExpenseNotFoundException.class,
                () -> service.deleteExpense(999L)
        );

        verify(repository).findById(999L);

        verify(repository, never())
                .delete(any(Expense.class));
    }
}