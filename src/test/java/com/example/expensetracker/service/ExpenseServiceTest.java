package com.example.expensetracker.service;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.entity.User;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;
import com.example.expensetracker.exception.InvalidExpenseException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.authority.AuthorityUtils;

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
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    private static final Long USER_ID = 10L;
    private static final String USERNAME = "test-user";
    private static final Long OTHER_EXPENSE_ID = 200L;

    @Mock
    private ExpenseRepository repository;

    @Mock
    private UserRepository userRepository;

    private ExpenseService service;
    private Expense expense;
    private ExpenseRequestDTO request;
    private User currentUser;

    @BeforeEach
    void setUp() {

        ExpenseMapper mapper = new ExpenseMapper();
        service = new ExpenseService(repository, mapper, userRepository);

        currentUser = new User(USERNAME, "unused-test-password");
        ReflectionTestUtils.setField(currentUser, "id", USER_ID);

        // An authenticated user for the ordinary service tests.
        authenticate(USERNAME);

        // Authentication-negative tests deliberately do not use this fixture.
        lenient().when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(currentUser));

        LocalDate date = LocalDate.now();

        expense = new Expense();
        expense.setId(1L);
        expense.setTitle("Lunch");
        expense.setAmount(new BigDecimal("150.00"));
        expense.setCategory(ExpenseCategory.FOOD);
        expense.setExpenseDate(date);
        expense.setDescription("Office cafeteria");
        expense.setUser(currentUser);
        ReflectionTestUtils.setField(expense, "version", 0L);

        request = new ExpenseRequestDTO();
        request.setTitle("Lunch");
        request.setAmount(new BigDecimal("150.00"));
        request.setCategory(ExpenseCategory.FOOD);
        request.setExpenseDate(date);
        request.setDescription("Office cafeteria");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // TEST 1: ADD EXPENSE WITH CURRENT USER OWNERSHIP
    @Test
    void testAddExpense() {
        when(repository.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense savedExpense = invocation.getArgument(0);
            savedExpense.setId(1L);
            ReflectionTestUtils.setField(savedExpense, "version", 0L);
            return savedExpense;
        });

        ExpenseResponseDTO response = service.addExpense(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Lunch", response.getTitle());
        assertEquals(new BigDecimal("150.00"), response.getAmount());
        assertEquals(ExpenseCategory.FOOD, response.getCategory());
        assertEquals(0L, response.getVersion());

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(repository).save(captor.capture());
        assertSame(currentUser, captor.getValue().getUser());
        assertEquals(USER_ID, captor.getValue().getUser().getId());
        verify(userRepository).findByUsername(USERNAME);
    }

    // TEST 2: GET ALL EXPENSES WITH USER-SPECIFIC PAGINATION
    @Test
    void testGetAllExpenses() {
        Pageable pageable = page(0, 10);
        Page<Expense> expensePage = new PageImpl<>(List.of(expense), pageable, 1);

        when(repository.findByUserId(USER_ID, pageable)).thenReturn(expensePage);

        Page<ExpenseResponseDTO> result = service.getAllExpenses(0, 10);

        assertEquals(1, result.getContent().size());
        assertEquals("Lunch", result.getContent().get(0).getTitle());
        assertEquals(0, result.getNumber());
        assertEquals(10, result.getSize());
        assertEquals(1L, result.getTotalElements());
        assertEquals(1, result.getTotalPages());

        verify(repository).findByUserId(USER_ID, pageable);
        verify(repository, never()).findAll();
        verify(repository, never()).findAll(any(Pageable.class));
    }

    // TEST 3: GET EXPENSE BY ID AND USER ID
    @Test
    void testGetExpenseById() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(expense));

        ExpenseResponseDTO response = service.getExpenseById(1L);

        assertEquals(1L, response.getId());
        assertEquals("Lunch", response.getTitle());
        assertEquals(new BigDecimal("150.00"), response.getAmount());
        assertEquals(0L, response.getVersion());

        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository, never()).findById(anyLong());
    }

    // TEST 4: EXPENSE NOT FOUND
    @Test
    void testGetExpenseByIdNotFound() {
        when(repository.findByIdAndUserId(999L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class, () -> service.getExpenseById(999L));

        verify(repository).findByIdAndUserId(999L, USER_ID);
    }

    // TEST 5: UPDATE EXPENSE WITH VALID VERSION
    @Test
    void testUpdateExpense() {
        request.setTitle("Dinner");
        request.setAmount(new BigDecimal("300.00"));
        request.setVersion(0L);

        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(expense));

        when(repository.saveAndFlush(any(Expense.class))).thenAnswer(invocation -> {
            Expense updatedExpense = invocation.getArgument(0);
            ReflectionTestUtils.setField(updatedExpense, "version", 1L);
            return updatedExpense;
        });

        ExpenseResponseDTO response = service.updateExpense(1L, request);

        assertEquals(1L, response.getId());
        assertEquals("Dinner", response.getTitle());
        assertEquals(new BigDecimal("300.00"), response.getAmount());
        assertEquals(1L, response.getVersion());
        assertSame(currentUser, expense.getUser());

        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository).saveAndFlush(expense);
    }

    // TEST 6: DELETE OWN EXPENSE
    @Test
    void testDeleteExpense() {
        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(expense));

        service.deleteExpense(1L);

        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository).delete(expense);
    }

    // TEST 7: FILTER BY CATEGORY
    @Test
    void testGetExpensesByCategory() {
        when(repository.findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD))
                .thenReturn(List.of(expense));

        List<ExpenseResponseDTO> expenses = service.getExpensesByCategory("FOOD");

        assertEquals(1, expenses.size());
        assertEquals(ExpenseCategory.FOOD, expenses.get(0).getCategory());

        verify(repository).findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD);
    }

    // TEST 8: CALCULATE USER TOTAL EXPENSES
    @Test
    void testGetTotalExpenses() {
        BigDecimal expectedTotal = new BigDecimal("600.00");

        when(repository.calculateTotalExpenses(USER_ID)).thenReturn(expectedTotal);

        assertEquals(expectedTotal, service.getTotalExpenses());

        verify(repository, times(1)).calculateTotalExpenses(USER_ID);
        verifyNoExpenseLoading();
    }

    // TEST 9: TOTAL WITH NO EXPENSES
    @Test
    void testGetTotalExpensesWhenEmpty() {
        when(repository.calculateTotalExpenses(USER_ID)).thenReturn(BigDecimal.ZERO);

        assertEquals(BigDecimal.ZERO, service.getTotalExpenses());

        verify(repository, times(1)).calculateTotalExpenses(USER_ID);
        verifyNoExpenseLoading();
    }

    // TEST 10: UPDATE WITH OUTDATED VERSION
    @Test
    void testUpdateExpenseWithOutdatedVersion() {
        ReflectionTestUtils.setField(expense, "version", 1L);
        request.setVersion(0L);

        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(expense));

        assertThrows(ConcurrentExpenseUpdateException.class, () -> service.updateExpense(1L, request));

        verify(repository).findByIdAndUserId(1L, USER_ID);
        verify(repository, never()).saveAndFlush(any(Expense.class));
    }

    // TEST 11: UPDATE WITHOUT VERSION
    @Test
    void testUpdateExpenseWithoutVersion() {
        request.setVersion(null);

        when(repository.findByIdAndUserId(1L, USER_ID)).thenReturn(Optional.of(expense));

        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.updateExpense(1L, request));

        assertEquals("Expense version is required for updating", exception.getMessage());
        verify(repository, never()).saveAndFlush(any(Expense.class));
    }

    // TEST 12: UPDATE NONEXISTENT EXPENSE
    @Test
    void testUpdateExpenseNotFound() {
        request.setVersion(0L);

        when(repository.findByIdAndUserId(999L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class, () -> service.updateExpense(999L, request));

        verify(repository).findByIdAndUserId(999L, USER_ID);
        verify(repository, never()).saveAndFlush(any(Expense.class));
    }

    // TEST 13: DELETE NONEXISTENT EXPENSE
    @Test
    void testDeleteExpenseNotFound() {
        when(repository.findByIdAndUserId(999L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class, () -> service.deleteExpense(999L));

        verify(repository).findByIdAndUserId(999L, USER_ID);
        verify(repository, never()).delete(any(Expense.class));
    }

    // TEST 14: MISSING CATEGORY
    @Test
    void testAddExpenseWithoutCategory() {
        request.setCategory(null);

        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.addExpense(request));

        assertEquals("Category is required", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 15: MISSING CUSTOM CATEGORY
    @Test
    void testAddExpenseWithoutCustomCategory() {
        request.setCategory(ExpenseCategory.OTHER);
        request.setCustomCategory(null);

        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.addExpense(request));

        assertEquals("Custom category is required", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 16: CUSTOM CATEGORY EXCEEDS MAXIMUM LENGTH
    @Test
    void testAddExpenseWithLongCustomCategory() {
        request.setCategory(ExpenseCategory.OTHER);
        request.setCustomCategory("A".repeat(51));

        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.addExpense(request));

        assertEquals("Custom category cannot exceed 50 characters", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 17: INVALID CUSTOM CATEGORY
    @Test
    void testAddExpenseWithInvalidCustomCategory() {
        request.setCategory(ExpenseCategory.OTHER);
        request.setCustomCategory("Travel123");

        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.addExpense(request));

        assertEquals("Custom category must contain only letters and spaces", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 18: INVALID CATEGORY FILTER
    @Test
    void testGetExpensesByInvalidCategory() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getExpensesByCategory("INVALID"));

        assertEquals("Invalid expense category", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 19: NULL CATEGORY FILTER
    @Test
    void testGetExpensesByNullCategory() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getExpensesByCategory(null));

        assertEquals("Category is required", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 20: BLANK CATEGORY FILTER
    @Test
    void testGetExpensesByBlankCategory() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getExpensesByCategory("   "));

        assertEquals("Category is required", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 21: CATEGORY NORMALIZATION
    @Test
    void testGetExpensesByLowercaseCategory() {
        when(repository.findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD))
                .thenReturn(List.of(expense));

        List<ExpenseResponseDTO> expenses = service.getExpensesByCategory("  food  ");

        assertEquals(1, expenses.size());
        assertEquals(ExpenseCategory.FOOD, expenses.get(0).getCategory());
        verify(repository).findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD);
    }

    // TEST 22: VERIFY PAGINATION PARAMETERS
    @Test
    void testPaginationParameters() {
        when(repository.findByUserId(eq(USER_ID), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    return new PageImpl<>(List.of(expense), pageable, 21);
                });

        Page<ExpenseResponseDTO> result = service.getAllExpenses(2, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByUserId(eq(USER_ID), captor.capture());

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
        when(repository.findByUserId(eq(USER_ID), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    return Page.<Expense>empty(pageable);
                });

        service.getAllExpenses(0, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByUserId(eq(USER_ID), captor.capture());

        assertEquals(expenseSort(), captor.getValue().getSort());
    }

    // TEST 24: NEGATIVE PAGE NUMBER
    @Test
    void testNegativePageNumber() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getAllExpenses(-1, 10));

        assertEquals("Page number cannot be negative", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 25: ZERO PAGE SIZE
    @Test
    void testZeroPageSize() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getAllExpenses(0, 0));

        assertEquals("Page size must be between 1 and 100", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 26: NEGATIVE PAGE SIZE
    @Test
    void testNegativePageSize() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getAllExpenses(0, -5));

        assertEquals("Page size must be between 1 and 100", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 27: PAGE SIZE EXCEEDS MAXIMUM LIMIT
    @Test
    void testPageSizeExceedsMaximum() {
        InvalidExpenseException exception = assertThrows(
                InvalidExpenseException.class, () -> service.getAllExpenses(0, 101));

        assertEquals("Page size must be between 1 and 100", exception.getMessage());
        verifyNoInteractions(repository);
    }

    // TEST 28: EMPTY EXPENSE PAGE
    @Test
    void testEmptyExpensePage() {
        Pageable pageable = page(0, 10);
        when(repository.findByUserId(USER_ID, pageable)).thenReturn(Page.empty(pageable));

        Page<ExpenseResponseDTO> result = service.getAllExpenses(0, 10);

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertFalse(result.hasNext());
        assertFalse(result.hasPrevious());

        verify(repository).findByUserId(USER_ID, pageable);
    }

    // TEST 29: MAXIMUM VALID PAGE SIZE
    @Test
    void testMaximumValidPageSize() {
        Pageable pageable = page(0, 100);
        when(repository.findByUserId(USER_ID, pageable)).thenReturn(Page.empty(pageable));

        Page<ExpenseResponseDTO> result = service.getAllExpenses(0, 100);

        assertEquals(100, result.getSize());
        verify(repository).findByUserId(USER_ID, pageable);
    }

    // TEST 30: TOTAL TRANSACTIONS
    @Test
    void testGetTotalTransactions() {
        when(repository.countByUserId(USER_ID)).thenReturn(45L);

        assertEquals(45L, service.getTotalTransactions());

        verify(repository).countByUserId(USER_ID);
        verify(repository, never()).count();
        verifyNoExpenseLoading();
    }

    // TEST 31: TOTAL TRANSACTIONS WHEN EMPTY
    @Test
    void testGetTotalTransactionsWhenEmpty() {
        when(repository.countByUserId(USER_ID)).thenReturn(0L);

        assertEquals(0L, service.getTotalTransactions());

        verify(repository).countByUserId(USER_ID);
        verify(repository, never()).count();
        verifyNoExpenseLoading();
    }

    // ADDITIONAL CATEGORY AND OWNERSHIP TESTS

    // TEST 32: PAGINATED DASHBOARD FILTER USES CURRENT USER
    @Test
    void testGetAllExpensesWithCategoryFilter() {
        Pageable pageable = page(0, 10);
        when(repository.findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD, pageable))
                .thenReturn(new PageImpl<>(List.of(expense), pageable, 1));

        Page<ExpenseResponseDTO> result = service.getAllExpenses(0, 10, "food");

        assertEquals(1L, result.getTotalElements());
        assertEquals(ExpenseCategory.FOOD, result.getContent().get(0).getCategory());
        verify(repository).findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD, pageable);
    }

    // TEST 33: PAGINATED CATEGORY ENDPOINT USES CURRENT USER
    @Test
    void testGetPaginatedExpensesByCategory() {
        Pageable pageable = page(0, 5);
        when(repository.findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD, pageable))
                .thenReturn(new PageImpl<>(List.of(expense), pageable, 1));

        Page<ExpenseResponseDTO> result = service.getExpensesByCategory("FOOD", 0, 5);

        assertEquals(1L, result.getTotalElements());
        assertEquals(5, result.getSize());
        verify(repository).findByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD, pageable);
    }

    // TEST 34: ALL CATEGORY FILTER STILL USES CURRENT USER
    @Test
    void testGetAllExpensesWithAllCategoryFilter() {
        Pageable pageable = page(0, 10);
        when(repository.findByUserId(USER_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(expense), pageable, 1));

        assertEquals(1L, service.getAllExpenses(0, 10, "ALL").getTotalElements());

        verify(repository).findByUserId(USER_ID, pageable);
    }

    // TEST 35: FILTERED TOTAL USES CURRENT USER
    @Test
    void testGetFilteredTotalExpenses() {
        BigDecimal total = new BigDecimal("150.00");
        when(repository.calculateTotalExpensesByCategory(USER_ID, ExpenseCategory.FOOD))
                .thenReturn(total);

        assertEquals(total, service.getTotalExpenses("FOOD"));

        verify(repository).calculateTotalExpensesByCategory(USER_ID, ExpenseCategory.FOOD);
        verifyNoExpenseLoading();
    }

    // TEST 36: FILTERED COUNT USES CURRENT USER
    @Test
    void testGetFilteredTotalTransactions() {
        when(repository.countByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD))
                .thenReturn(3L);

        assertEquals(3L, service.getTotalTransactions("FOOD"));

        verify(repository).countByUserIdAndCategory(USER_ID, ExpenseCategory.FOOD);
    }

    // TEST 37: SUMMARY USES CURRENT USER
    @Test
    void testGetCategorySummaries() {
        ExpenseRepository.CategorySummary summary = mock(ExpenseRepository.CategorySummary.class);
        when(repository.findCategorySummaries(USER_ID)).thenReturn(List.of(summary));

        assertEquals(List.of(summary), service.getCategorySummaries());

        verify(repository).findCategorySummaries(USER_ID);
    }

    // TEST 38: MISSING AUTHENTICATION
    @Test
    void testRejectUnauthenticatedRead() {
        SecurityContextHolder.clearContext();

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> service.getAllExpenses(0, 10));

        verifyNoInteractions(repository, userRepository);
    }

    // TEST 39: ANONYMOUS AUTHENTICATION MUST NOT GRANT ACCESS
    @Test
    void testRejectAnonymousAuthentication() {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new AnonymousAuthenticationToken(
                "test-key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
        SecurityContextHolder.setContext(context);

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> service.getTotalExpenses());

        verifyNoInteractions(repository, userRepository);
    }

    // TEST 40: AUTHENTICATED USER NO LONGER EXISTS
    @Test
    void testRejectAuthenticatedUserNotFound() {
        authenticate("missing-user");
        when(userRepository.findByUsername("missing-user")).thenReturn(Optional.empty());

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> service.getTotalTransactions());

        verify(userRepository).findByUsername("missing-user");
        verifyNoInteractions(repository);
    }

    // TEST 41: CANNOT READ ANOTHER USER'S EXPENSE
    @Test
    void testRejectReadOfAnotherUsersExpense() {
        when(repository.findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class,
                () -> service.getExpenseById(OTHER_EXPENSE_ID));

        verify(repository).findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID);
        verify(repository, never()).findById(anyLong());
    }

    // TEST 42: CANNOT UPDATE ANOTHER USER'S EXPENSE
    @Test
    void testRejectUpdateOfAnotherUsersExpense() {
        request.setVersion(0L);
        when(repository.findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class,
                () -> service.updateExpense(OTHER_EXPENSE_ID, request));

        verify(repository).findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID);
        verify(repository, never()).findById(anyLong());
        verify(repository, never()).saveAndFlush(any(Expense.class));
        verify(repository, never()).save(any(Expense.class));
    }

    // TEST 43: CANNOT DELETE ANOTHER USER'S EXPENSE
    @Test
    void testRejectDeleteOfAnotherUsersExpense() {
        when(repository.findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(ExpenseNotFoundException.class,
                () -> service.deleteExpense(OTHER_EXPENSE_ID));

        verify(repository).findByIdAndUserId(OTHER_EXPENSE_ID, USER_ID);
        verify(repository, never()).findById(anyLong());
        verify(repository, never()).delete(any(Expense.class));
        verify(repository, never()).deleteById(anyLong());
    }

    // TEST 44: UNAUTHENTICATED USER CANNOT CREATE AN EXPENSE
    @Test
    void testRejectUnauthenticatedCreate() {
        SecurityContextHolder.clearContext();

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> service.addExpense(request));

        verifyNoInteractions(repository, userRepository);
    }

    // HELPER METHODS

    private void authenticate(String username) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                username, null, AuthorityUtils.createAuthorityList("ROLE_USER")));
        SecurityContextHolder.setContext(context);
    }

    private Sort expenseSort() {
        return Sort.by("expenseDate").descending()
                .and(Sort.by("id").descending());
    }

    private Pageable page(int number, int size) {
        return PageRequest.of(number, size, expenseSort());
    }

    private void verifyNoExpenseLoading() {
        verify(repository, never()).findAll();
        verify(repository, never()).findAll(any(Pageable.class));
        verify(repository, never()).findByUserId(anyLong());
        verify(repository, never()).findByUserId(anyLong(), any(Pageable.class));
    }
}
