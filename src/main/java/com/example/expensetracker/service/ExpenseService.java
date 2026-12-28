package com.example.expensetracker.service;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.entity.User;

import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.repository.UserRepository;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.mapper.ExpenseMapper;

import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;
import com.example.expensetracker.exception.InvalidExpenseException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Objects;

@Service
@Validated
@Transactional(readOnly = true)
public class ExpenseService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ExpenseRepository repository;
    private final ExpenseMapper mapper;
    private final UserRepository userRepository;

    public ExpenseService(
            ExpenseRepository repository,
            ExpenseMapper mapper,
            UserRepository userRepository) {

        this.repository = repository;
        this.mapper = mapper;
        this.userRepository = userRepository;
    }


    // GET CURRENTLY LOGGED-IN USER

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new AuthenticationCredentialsNotFoundException(
                    "Please login to access your expenses"
            );
        }

        String username = authentication.getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() ->
                    new AuthenticationCredentialsNotFoundException(
                        "Authenticated user not found"
                    )
                );
    }


    // GET CURRENT USER ID

    private Long getCurrentUserId() {

        return getCurrentUser().getId();
    }


    // CREATE - WRITE TRANSACTION

    @Transactional
    public ExpenseResponseDTO addExpense(
            @NotNull @Valid ExpenseRequestDTO request) {

        User currentUser = getCurrentUser();

        validateCustomCategory(request);

        Expense expense = mapper.toEntity(request);

        // Associate expense with logged-in user
        expense.setUser(currentUser);

        Expense savedExpense = repository.save(expense);

        return mapper.toResponseDTO(savedExpense);
    }


    // READ ALL - USER-SPECIFIC PAGINATION

    public Page<ExpenseResponseDTO> getAllExpenses(
            int page,
            int size) {

        Long userId = getCurrentUserId();

        Pageable pageable = createPageable(page, size);

        return repository.findByUserId(userId, pageable)
                .map(mapper::toResponseDTO);
    }


    // READ ALL WITH OPTIONAL CATEGORY FILTER

    public Page<ExpenseResponseDTO> getAllExpenses(
            int page,
            int size,
            String category) {

        if (isAllCategories(category)) {

            return getAllExpenses(page, size);
        }

        Long userId = getCurrentUserId();

        ExpenseCategory expenseCategory =
                parseCategory(category);

        Pageable pageable = createPageable(page, size);

        return repository.findByUserIdAndCategory(
                    userId,
                    expenseCategory,
                    pageable
                )
                .map(mapper::toResponseDTO);
    }


    // READ BY ID - OWNERSHIP CHECK

    public ExpenseResponseDTO getExpenseById(Long id) {

        Expense expense = findExpense(id);

        return mapper.toResponseDTO(expense);
    }


    // UPDATE WITH OPTIMISTIC LOCKING

    @Transactional
    public ExpenseResponseDTO updateExpense(
            Long id,
            @NotNull @Valid ExpenseRequestDTO request) {

        Expense existingExpense = findExpense(id);

        validateVersion(request, existingExpense);

        validateCustomCategory(request);

        mapper.updateEntity(existingExpense, request);

        Expense updatedExpense =
                repository.saveAndFlush(existingExpense);

        return mapper.toResponseDTO(updatedExpense);
    }


    // DELETE - OWNERSHIP CHECK

    @Transactional
    public void deleteExpense(Long id) {

        Expense expense = findExpense(id);

        repository.delete(expense);
    }


    // FILTER USER EXPENSES BY CATEGORY

    public List<ExpenseResponseDTO> getExpensesByCategory(
            String category) {

        Long userId = getCurrentUserId();

        ExpenseCategory expenseCategory =
                parseCategory(category);

        List<Expense> expenses =
                repository.findByUserIdAndCategory(
                    userId,
                    expenseCategory
                );

        List<ExpenseResponseDTO> responseList =
                new ArrayList<>();

        for (Expense expense : expenses) {

            responseList.add(
                mapper.toResponseDTO(expense)
            );
        }

        return responseList;
    }


    // FILTER USER EXPENSES WITH PAGINATION

    public Page<ExpenseResponseDTO> getExpensesByCategory(
            String category,
            int page,
            int size) {

        Long userId = getCurrentUserId();

        ExpenseCategory expenseCategory =
                parseCategory(category);

        Pageable pageable = createPageable(page, size);

        return repository.findByUserIdAndCategory(
                    userId,
                    expenseCategory,
                    pageable
                )
                .map(mapper::toResponseDTO);
    }


    // TOTAL EXPENSES OF LOGGED-IN USER

    public BigDecimal getTotalExpenses() {

        Long userId = getCurrentUserId();

        return repository.calculateTotalExpenses(userId);
    }


    // USER TOTAL EXPENSES WITH CATEGORY FILTER

    public BigDecimal getTotalExpenses(String category) {

        if (isAllCategories(category)) {

            return getTotalExpenses();
        }

        Long userId = getCurrentUserId();

        ExpenseCategory expenseCategory =
                parseCategory(category);

        return repository.calculateTotalExpensesByCategory(
                userId,
                expenseCategory
        );
    }


    // TOTAL TRANSACTIONS OF LOGGED-IN USER

    public long getTotalTransactions() {

        Long userId = getCurrentUserId();

        return repository.countByUserId(userId);
    }


    // USER TRANSACTIONS WITH CATEGORY FILTER

    public long getTotalTransactions(String category) {

        if (isAllCategories(category)) {

            return getTotalTransactions();
        }

        Long userId = getCurrentUserId();

        ExpenseCategory expenseCategory =
                parseCategory(category);

        return repository.countByUserIdAndCategory(
                userId,
                expenseCategory
        );
    }


    // USER-SPECIFIC CATEGORY SUMMARIES

    public List<ExpenseRepository.CategorySummary>
            getCategorySummaries() {

        Long userId = getCurrentUserId();

        return repository.findCategorySummaries(userId);
    }


    // CHECK WHETHER ALL CATEGORIES ARE SELECTED

    private boolean isAllCategories(String category) {

        return category == null
                || category.isBlank()
                || "ALL".equalsIgnoreCase(category.trim());
    }


    // CREATE REUSABLE PAGEABLE OBJECT

    private Pageable createPageable(int page, int size) {

        validatePagination(page, size);

        Sort sort = Sort.by("expenseDate")
                .descending()
                .and(Sort.by("id").descending());

        return PageRequest.of(page, size, sort);
    }


    // FIND EXPENSE WITH OWNERSHIP CHECK

    private Expense findExpense(Long id) {

        Long userId = getCurrentUserId();

        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() ->
                    new ExpenseNotFoundException(
                        "Expense not found with ID: " + id
                    )
                );
    }


    // VALIDATE PAGINATION PARAMETERS

    private void validatePagination(int page, int size) {

        if (page < 0) {

            throw new InvalidExpenseException(
                "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {

            throw new InvalidExpenseException(
                "Page size must be between 1 and "
                + MAX_PAGE_SIZE
            );
        }
    }


    // VALIDATE VERSION - OPTIMISTIC LOCKING

    private void validateVersion(
            ExpenseRequestDTO request,
            Expense existingExpense) {

        if (request.getVersion() == null) {

            throw new InvalidExpenseException(
                "Expense version is required for updating"
            );
        }

        if (!Objects.equals(
                request.getVersion(),
                existingExpense.getVersion())) {

            throw new ConcurrentExpenseUpdateException(
                "This expense has already been modified. "
                + "Please reload the page and try again."
            );
        }
    }


    // VALIDATE CATEGORY AND CUSTOM CATEGORY

    private void validateCustomCategory(
            ExpenseRequestDTO request) {

        if (request.getCategory() == null) {

            throw new InvalidExpenseException(
                "Category is required"
            );
        }

        if (request.getCategory() == ExpenseCategory.OTHER) {

            String custom = request.getCustomCategory();

            if (custom == null || custom.isBlank()) {

                throw new InvalidExpenseException(
                    "Custom category is required"
                );
            }

            if (custom.length() > 50) {

                throw new InvalidExpenseException(
                    "Custom category cannot exceed 50 characters"
                );
            }

            if (!custom.matches("[A-Za-z]+( [A-Za-z]+)*")) {

                throw new InvalidExpenseException(
                    "Custom category must contain only letters and spaces"
                );
            }
        }
    }


    // VALIDATE AND CONVERT CATEGORY FILTER

    private ExpenseCategory parseCategory(String category) {

        if (category == null || category.isBlank()) {

            throw new InvalidExpenseException(
                "Category is required"
            );
        }

        try {

            return ExpenseCategory.valueOf(
                category.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {

            throw new InvalidExpenseException(
                "Invalid expense category"
            );
        }
    }
}