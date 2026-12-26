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


    // READ ALL - READ-ONLY TRANSACTION

    public List<ExpenseResponseDTO> getAllExpenses() {

        List<Expense> expenses = repository.findAll();

        List<ExpenseResponseDTO> responseList =
                new ArrayList<>();

        for (Expense expense : expenses) {

            responseList.add(
                mapper.toResponseDTO(expense)
            );
        }

        return responseList;
    }


    // READ BY ID - READ-ONLY TRANSACTION

    public ExpenseResponseDTO getExpenseById(Long id) {

        Expense expense = findExpense(id);

        return mapper.toResponseDTO(expense);
    }


    // UPDATE WITH OPTIMISTIC LOCKING - WRITE TRANSACTION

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


    // DELETE - WRITE TRANSACTION

    @Transactional
    public void deleteExpense(Long id) {

        Expense expense = findExpense(id);

        repository.delete(expense);
    }


    // FILTER BY CATEGORY - READ-ONLY TRANSACTION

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


    // TOTAL EXPENSES - READ-ONLY TRANSACTION

    public BigDecimal getTotalExpenses() {

        return repository.calculateTotalExpenses();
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