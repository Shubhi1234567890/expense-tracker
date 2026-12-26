package com.example.expensetracker.service;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;
import com.example.expensetracker.exception.ConcurrentExpenseUpdateException;
import com.example.expensetracker.exception.InvalidExpenseException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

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

    public ExpenseService(
            ExpenseRepository repository,
            ExpenseMapper mapper) {

        this.repository = repository;
        this.mapper = mapper;
    }


    // CREATE - WRITE TRANSACTION

    @Transactional
    public ExpenseResponseDTO addExpense(
            @NotNull @Valid ExpenseRequestDTO request) {

        validateCustomCategory(request);

        Expense expense = mapper.toEntity(request);

        Expense savedExpense = repository.save(expense);

        return mapper.toResponseDTO(savedExpense);
    }


    // READ ALL - PAGINATION AND SORTING

    public Page<ExpenseResponseDTO> getAllExpenses(
            int page,
            int size) {

        Pageable pageable = createPageable(page, size);

        return repository.findAll(pageable)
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

        ExpenseCategory expenseCategory =
                parseCategory(category);

        Pageable pageable = createPageable(page, size);

        return repository.findByCategory(
                    expenseCategory,
                    pageable
                )
                .map(mapper::toResponseDTO);
    }


    // READ BY ID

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


    // DELETE

    @Transactional
    public void deleteExpense(Long id) {

        Expense expense = findExpense(id);

        repository.delete(expense);
    }


    // EXISTING FILTER BY CATEGORY

    public List<ExpenseResponseDTO> getExpensesByCategory(
            String category) {

        ExpenseCategory expenseCategory =
                parseCategory(category);

        List<Expense> expenses =
                repository.findByCategory(expenseCategory);

        List<ExpenseResponseDTO> responseList =
                new ArrayList<>();

        for (Expense expense : expenses) {

            responseList.add(
                mapper.toResponseDTO(expense)
            );
        }

        return responseList;
    }


    // FILTER BY CATEGORY WITH PAGINATION

    public Page<ExpenseResponseDTO> getExpensesByCategory(
            String category,
            int page,
            int size) {

        ExpenseCategory expenseCategory =
                parseCategory(category);

        Pageable pageable = createPageable(page, size);

        return repository.findByCategory(
                    expenseCategory,
                    pageable
                )
                .map(mapper::toResponseDTO);
    }


    // TOTAL EXPENSES - ALL CATEGORIES

    public BigDecimal getTotalExpenses() {

        return repository.calculateTotalExpenses();
    }


    // TOTAL EXPENSES - OPTIONAL CATEGORY FILTER

    public BigDecimal getTotalExpenses(String category) {

        if (isAllCategories(category)) {

            return getTotalExpenses();
        }

        ExpenseCategory expenseCategory =
                parseCategory(category);

        return repository.calculateTotalExpensesByCategory(
                expenseCategory
        );
    }


    // TOTAL TRANSACTIONS - ALL CATEGORIES

    public long getTotalTransactions() {

        return repository.count();
    }


    // TOTAL TRANSACTIONS - OPTIONAL CATEGORY FILTER

    public long getTotalTransactions(String category) {

        if (isAllCategories(category)) {

            return getTotalTransactions();
        }

        ExpenseCategory expenseCategory =
                parseCategory(category);

        return repository.countByCategory(
                expenseCategory
        );
    }


    // CATEGORY-WISE EXPENSE SUMMARIES

    public List<ExpenseRepository.CategorySummary>
            getCategorySummaries() {

        return repository.findCategorySummaries();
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

        return PageRequest.of(
                page,
                size,
                sort
        );
    }


    // FIND ENTITY BY ID

    private Expense findExpense(Long id) {

        return repository.findById(id)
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