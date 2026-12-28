package com.example.expensetracker.controller;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.service.ExpenseService;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.exception.GlobalExceptionHandler;
import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.InvalidExpenseException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.http.MediaType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

@WebMvcTest(ExpenseController.class)
@Import(GlobalExceptionHandler.class)
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExpenseService service;

    private ExpenseResponseDTO response;

    private String validRequest;


    // COMMON TEST DATA

    @BeforeEach
    void setUp() {

        response = new ExpenseResponseDTO(
                1L,
                "Lunch",
                new BigDecimal("150.00"),
                ExpenseCategory.FOOD,
                null,
                LocalDate.now(),
                "Office cafeteria"
        );

        response.setVersion(0L);

        validRequest = """
            {
                "title": "Lunch",
                "amount": 150.00,
                "category": "FOOD",
                "expenseDate": "%s",
                "description": "Office cafeteria",
                "version": 0
            }
            """.formatted(LocalDate.now());
    }


    // TEST 1 - CREATE VALID EXPENSE

    @Test
    void shouldCreateExpense() throws Exception {

        when(service.addExpense(any(ExpenseRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Lunch"))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.category").value("FOOD"));

        verify(service).addExpense(any(ExpenseRequestDTO.class));
    }


    // TEST 2 - GET ALL EXPENSES

    @Test
    void shouldGetAllExpenses() throws Exception {

        Page<ExpenseResponseDTO> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 10),
                        1
                );

        when(service.getAllExpenses(0, 10, "ALL"))
                .thenReturn(page);

        mockMvc.perform(get("/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Lunch"))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(10))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(1));

        verify(service).getAllExpenses(0, 10, "ALL");
    }


    // TEST 3 - GET EXPENSE BY ID

    @Test
    void shouldGetExpenseById() throws Exception {

        when(service.getExpenseById(1L))
                .thenReturn(response);

        mockMvc.perform(get("/expenses/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Lunch"));

        verify(service).getExpenseById(1L);
    }


    // TEST 4 - EXPENSE NOT FOUND

    @Test
    void shouldReturn404WhenExpenseNotFound() throws Exception {

        when(service.getExpenseById(999L))
                .thenThrow(new ExpenseNotFoundException(
                        "Expense not found with ID: 999"
                ));

        mockMvc.perform(get("/expenses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Expense not found with ID: 999"))
                .andExpect(jsonPath("$.path")
                        .value("/expenses/999"));
    }


    // TEST 5 - UPDATE EXPENSE

    @Test
    void shouldUpdateExpense() throws Exception {

        ExpenseResponseDTO updatedResponse =
                new ExpenseResponseDTO(
                        1L,
                        "Dinner",
                        new BigDecimal("300.00"),
                        ExpenseCategory.FOOD,
                        null,
                        LocalDate.now(),
                        "Office cafeteria"
                );

        updatedResponse.setVersion(1L);

        String updatedRequest = validRequest
                .replace("Lunch", "Dinner")
                .replace("150.00", "300.00");

        when(service.updateExpense(
                eq(1L),
                any(ExpenseRequestDTO.class)))
                .thenReturn(updatedResponse);

        mockMvc.perform(put("/expenses/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(updatedRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dinner"))
                .andExpect(jsonPath("$.amount").value(300.00))
                .andExpect(jsonPath("$.version").value(1));

        verify(service).updateExpense(
                eq(1L),
                any(ExpenseRequestDTO.class)
        );
    }


    // TEST 6 - DELETE EXPENSE

    @Test
    void shouldDeleteExpense() throws Exception {

        doNothing().when(service).deleteExpense(1L);

        mockMvc.perform(delete("/expenses/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).deleteExpense(1L);
    }


    // TEST 7 - DELETE NONEXISTENT EXPENSE

    @Test
    void shouldReturn404WhenDeletingMissingExpense()
            throws Exception {

        doThrow(new ExpenseNotFoundException(
                "Expense not found with ID: 999"))
                .when(service).deleteExpense(999L);

        mockMvc.perform(delete("/expenses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }


    // TEST 8 - NEGATIVE EXPENSE AMOUNT

    @Test
    void shouldRejectNegativeAmount() throws Exception {

        String invalidRequest =
                validRequest.replace("150.00", "-100.00");

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.errors.amount").exists());

        verifyNoInteractions(service);
    }


    // TEST 9 - ZERO EXPENSE AMOUNT

    @Test
    void shouldRejectZeroAmount() throws Exception {

        String invalidRequest =
                validRequest.replace("150.00", "0.00");

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());

        verifyNoInteractions(service);
    }


    // TEST 10 - EMPTY TITLE

    @Test
    void shouldRejectEmptyTitle() throws Exception {

        String invalidRequest =
                validRequest.replace("\"Lunch\"", "\"\"");

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(service);
    }


    // TEST 11 - INVALID CATEGORY IN REQUEST BODY

    @Test
    void shouldRejectInvalidCategory() throws Exception {

        String invalidRequest =
                validRequest.replace("FOOD", "INVALID");

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body or data format"));

        verifyNoInteractions(service);
    }


    // TEST 12 - OTHER WITHOUT CUSTOM CATEGORY

    @Test
    void shouldRejectMissingCustomCategory() throws Exception {

        String invalidRequest =
                validRequest.replace("FOOD", "OTHER");

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"));

        verifyNoInteractions(service);
    }


    // TEST 13 - NUMERIC CUSTOM CATEGORY

    @Test
    void shouldRejectNumericCustomCategory() throws Exception {

        String invalidRequest = """
            {
                "title": "Lunch",
                "amount": 150.00,
                "category": "OTHER",
                "customCategory": "12345",
                "expenseDate": "%s"
            }
            """.formatted(LocalDate.now());

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customCategory")
                        .exists());

        verifyNoInteractions(service);
    }


    // TEST 14 - OPTIMISTIC LOCKING CONFLICT

    @Test
    void shouldReturn409ForConcurrentUpdate() throws Exception {

        when(service.updateExpense(
                eq(1L),
                any(ExpenseRequestDTO.class)))
                .thenThrow(new ConcurrentExpenseUpdateException(
                        "Concurrent update detected"
                ));

        mockMvc.perform(put("/expenses/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(validRequest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "This expense has already been modified. "
                        + "Please reload and try again."
                ));
    }


    // TEST 15 - INVALID ID FORMAT

    @Test
    void shouldRejectInvalidIdFormat() throws Exception {

        mockMvc.perform(get("/expenses/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(service);
    }


    // TEST 16 - INVALID JSON

    @Test
    void shouldRejectMalformedJson() throws Exception {

        mockMvc.perform(post("/expenses")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body or data format"));

        verifyNoInteractions(service);
    }


    // TEST 17 - NEGATIVE PAGE NUMBER

    @Test
    void shouldRejectNegativePageNumber() throws Exception {

        when(service.getAllExpenses(-1, 10, "ALL"))
                .thenThrow(new InvalidExpenseException(
                        "Page number cannot be negative"
                ));

        mockMvc.perform(get("/expenses")
                .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page number cannot be negative"));
    }


    // TEST 18 - INVALID PAGE SIZE

    @Test
    void shouldRejectInvalidPageSize() throws Exception {

        when(service.getAllExpenses(0, 101, "ALL"))
                .thenThrow(new InvalidExpenseException(
                        "Page size must be between 1 and 100"
                ));

        mockMvc.perform(get("/expenses")
                .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page size must be between 1 and 100"));
    }


    // TEST 19 - PAGINATION

    @Test
    void shouldReturnCorrectPagination() throws Exception {

        Page<ExpenseResponseDTO> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(1, 5),
                        6
                );

        when(service.getAllExpenses(1, 5, "ALL"))
                .thenReturn(page);

        mockMvc.perform(get("/expenses")
                .param("page", "1")
                .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(6))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        verify(service).getAllExpenses(1, 5, "ALL");
    }


    // TEST 20 - CATEGORY FILTER

    @Test
    void shouldFilterExpensesByCategory() throws Exception {

        Page<ExpenseResponseDTO> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 10),
                        1
                );

        when(service.getAllExpenses(0, 10, "FOOD"))
                .thenReturn(page);

        mockMvc.perform(get("/expenses")
                .param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].category")
                        .value("FOOD"));

        verify(service).getAllExpenses(0, 10, "FOOD");
    }


    // TEST 21 - EXISTING CATEGORY ENDPOINT

    @Test
    void shouldGetExpensesByCategory() throws Exception {

        when(service.getExpensesByCategory("FOOD"))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/expenses/category/FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("FOOD"));
    }


    // TEST 22 - PAGINATED CATEGORY ENDPOINT

    @Test
    void shouldGetPaginatedCategoryExpenses() throws Exception {

        Page<ExpenseResponseDTO> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 5),
                        1
                );

        when(service.getExpensesByCategory("FOOD", 0, 5))
                .thenReturn(page);

        mockMvc.perform(get("/expenses/category/FOOD/paged")
                .param("page", "0")
                .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].category")
                        .value("FOOD"))
                .andExpect(jsonPath("$.page.size").value(5));
    }


    // TEST 23 - INVALID CATEGORY FILTER

    @Test
    void shouldRejectInvalidCategoryFilter() throws Exception {

        when(service.getAllExpenses(0, 10, "INVALID"))
                .thenThrow(new InvalidExpenseException(
                        "Invalid expense category"
                ));

        mockMvc.perform(get("/expenses")
                .param("category", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid expense category"));
    }


    // TEST 24 - TOTAL EXPENSES

    @Test
    void shouldGetTotalExpenses() throws Exception {

        when(service.getTotalExpenses("ALL"))
                .thenReturn(new BigDecimal("1500.00"));

        mockMvc.perform(get("/expenses/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(1500.00));

        verify(service).getTotalExpenses("ALL");
    }


    // TEST 25 - FILTERED TOTAL EXPENSES

    @Test
    void shouldGetFilteredTotalExpenses() throws Exception {

        when(service.getTotalExpenses("FOOD"))
                .thenReturn(new BigDecimal("500.00"));

        mockMvc.perform(get("/expenses/total")
                .param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(500.00));

        verify(service).getTotalExpenses("FOOD");
    }


    // TEST 26 - TOTAL TRANSACTIONS

    @Test
    void shouldGetTotalTransactions() throws Exception {

        when(service.getTotalTransactions("ALL"))
                .thenReturn(10L);

        mockMvc.perform(get("/expenses/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(10));
    }


    // TEST 27 - FILTERED TRANSACTION COUNT

    @Test
    void shouldGetFilteredTransactionCount() throws Exception {

        when(service.getTotalTransactions("FOOD"))
                .thenReturn(3L);

        mockMvc.perform(get("/expenses/count")
                .param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(3));
    }


    // TEST 28 - CATEGORY-WISE SUMMARY (UPDATED)

    @Test
    void shouldGetCategorySummaries() throws Exception {

        ExpenseRepository.CategorySummary summary =
                new ExpenseRepository.CategorySummary() {

            @Override
            public ExpenseCategory getCategory() {
                return ExpenseCategory.FOOD;
            }

            @Override
            public BigDecimal getTotalAmount() {
                return new BigDecimal("500.00");
            }

            @Override
            public Long getTransactionCount() {
                return 2L;
            }
        };

        when(service.getCategorySummaries())
                .thenReturn(List.of(summary));

        mockMvc.perform(get("/expenses/summary")
                .accept(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("FOOD"))
                .andExpect(jsonPath("$[0].totalAmount").value(500.00))
                .andExpect(jsonPath("$[0].transactionCount").value(2));

        verify(service).getCategorySummaries();
    }


    // TEST 29 - EMPTY EXPENSE LIST

    @Test
    void shouldReturnEmptyExpensePage() throws Exception {

        when(service.getAllExpenses(0, 10, "ALL"))
                .thenReturn(Page.empty(PageRequest.of(0, 10)));

        mockMvc.perform(get("/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }


    // TEST 30 - UNEXPECTED SERVER ERROR

    @Test
    void shouldReturn500ForUnexpectedException() throws Exception {

        when(service.getExpenseById(1L))
                .thenThrow(new RuntimeException(
                        "Internal database error"
                ));

        mockMvc.perform(get("/expenses/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value(
                        "Something went wrong. Please try again."
                ));
    }
}