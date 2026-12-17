package com.example.expensetracker.service;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.repository.ExpenseRepository;
import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.mapper.ExpenseMapper;
import com.example.expensetracker.exception.ExpenseNotFoundException;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

@Service
public class ExpenseService {

    private final ExpenseRepository repository;
    private final ExpenseMapper mapper;

    public ExpenseService(
            ExpenseRepository repository,
            ExpenseMapper mapper) {

        this.repository = repository;
        this.mapper = mapper;
    }

    // CREATE
    public ExpenseResponseDTO addExpense(
            ExpenseRequestDTO request) {

        validateAmount(request.getAmount());

        Expense expense = mapper.toEntity(request);

        Expense savedExpense = repository.save(expense);

        return mapper.toResponseDTO(savedExpense);
    }

    // READ ALL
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

    // READ BY ID
    public ExpenseResponseDTO getExpenseById(Long id) {

        Expense expense = findExpense(id);

        return mapper.toResponseDTO(expense);
    }

    // UPDATE
    public ExpenseResponseDTO updateExpense(
            Long id,
            ExpenseRequestDTO request) {

        Expense existingExpense = findExpense(id);

        validateAmount(request.getAmount());

        mapper.updateEntity(existingExpense, request);

        Expense updatedExpense =
                repository.save(existingExpense);

        return mapper.toResponseDTO(updatedExpense);
    }

    // DELETE
    public void deleteExpense(Long id) {

        Expense expense = findExpense(id);

        repository.delete(expense);
    }

    // FILTER BY CATEGORY
    public List<ExpenseResponseDTO> getExpensesByCategory(
            String category) {

        List<Expense> expenses =
                repository.findByCategoryIgnoreCase(category);

        List<ExpenseResponseDTO> responseList =
                new ArrayList<>();

        for (Expense expense : expenses) {

            responseList.add(
                mapper.toResponseDTO(expense)
            );
        }

        return responseList;
    }

    // TOTAL EXPENSES
    public BigDecimal getTotalExpenses() {

        BigDecimal total = BigDecimal.ZERO;

        for (Expense expense : repository.findAll()) {

            total = total.add(expense.getAmount());
        }

        return total;
    }

    // FIND ENTITY BY ID
    private Expense findExpense(Long id) {

        return repository.findById(id)
            .orElseThrow(() ->
                new ExpenseNotFoundException( //it defines the exception object being thrown
                    "Expense not found with ID: " + id
                )
            );
    }

    // VALIDATE AMOUNT
    private void validateAmount(BigDecimal amount) {

        if (amount == null ||
            amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                "Expense amount must be positive"
            );
        }
    }
}