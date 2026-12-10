package com.example.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PastOrPresent;

public class ExpenseRequestDTO {

    @NotBlank(message = "Title is required")
    @Size(
        max = 100,
        message = "Title cannot exceed 100 characters"
    )
    private String title;


    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be greater than zero")
    @Digits(
        integer = 8,
        fraction = 2,
        message = "Amount must have at most 8 integer and 2 decimal digits"
    )
    private BigDecimal amount;


    @NotBlank(message = "Category is required")
    @Size(
        max = 50,
        message = "Category cannot exceed 50 characters"
    )
    private String category;


    @NotNull(message = "Expense date is required")
    @PastOrPresent(
        message = "Expense date cannot be in the future"
    )
    @DateTimeFormat(
         iso = DateTimeFormat.ISO.DATE
)
    private LocalDate expenseDate;


    @Size(
        max = 255,
        message = "Description cannot exceed 255 characters"
    )
    private String description;


    public ExpenseRequestDTO() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}