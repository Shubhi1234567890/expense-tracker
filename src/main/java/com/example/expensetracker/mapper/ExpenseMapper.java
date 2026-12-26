package com.example.expensetracker.mapper;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;

import org.springframework.stereotype.Component;

@Component
public class ExpenseMapper {

    // Request DTO to Entity
    public Expense toEntity(ExpenseRequestDTO request) {

        Expense expense = new Expense();

        expense.setTitle(request.getTitle());
        expense.setAmount(request.getAmount());
        expense.setCategory(request.getCategory());
        expense.setCustomCategory(
            request.getCategory() == ExpenseCategory.OTHER
                ? request.getCustomCategory()
                : null
        );
        expense.setExpenseDate(request.getExpenseDate());
        expense.setDescription(request.getDescription());

        return expense;
    }

    // Entity to Response DTO
    public ExpenseResponseDTO toResponseDTO(Expense expense) {

        ExpenseResponseDTO response = new ExpenseResponseDTO(
            expense.getId(),
            expense.getTitle(),
            expense.getAmount(),
            expense.getCategory(),
            expense.getCustomCategory(),
            expense.getExpenseDate(),
            expense.getDescription()
        );

        // Map version for optimistic locking
        response.setVersion(expense.getVersion());

        return response;
    }

    // Update existing Entity using Request DTO
    public void updateEntity(
            Expense existingExpense,
            ExpenseRequestDTO request) {

        existingExpense.setTitle(request.getTitle());
        existingExpense.setAmount(request.getAmount());
        existingExpense.setCategory(request.getCategory());
        existingExpense.setCustomCategory(
            request.getCategory() == ExpenseCategory.OTHER
                ? request.getCustomCategory()
                : null
        );
        existingExpense.setExpenseDate(request.getExpenseDate());
        existingExpense.setDescription(request.getDescription());
    }
}