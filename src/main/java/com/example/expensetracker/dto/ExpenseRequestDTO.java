package com.example.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.AssertTrue;

import com.example.expensetracker.entity.ExpenseCategory;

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


    @NotNull(message = "Category is required")
    private ExpenseCategory category;


    // CUSTOM CATEGORY VALIDATION

    @Size(
        max = 50,
        message = "Custom category cannot exceed 50 characters"
    )
    @Pattern(
        regexp = "^(?:[A-Za-z]+( [A-Za-z]+)*)?$",
        message = "Custom category must contain only letters and spaces"
    )
    private String customCategory;


    // CONDITIONAL VALIDATION

    @AssertTrue(
        message = "Custom category is required when OTHER is selected"
    )
    public boolean isCustomCategoryValid() {

        if (category == ExpenseCategory.OTHER) {

            return customCategory != null
                    && !customCategory.isBlank();
        }

        return true;
    }


    @NotNull(message = "Expense date is required")
    @PastOrPresent(
        message = "Expense date cannot be in the future"
    )
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expenseDate;


    @Size(
        max = 255,
        message = "Description cannot exceed 255 characters"
    )
    private String description;


    // OPTIMISTIC LOCKING

    @PositiveOrZero(message = "Version cannot be negative")
    private Long version;


    // CONSTRUCTOR

    public ExpenseRequestDTO() {
    }


    // GETTERS AND SETTERS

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


    public ExpenseCategory getCategory() {
        return category;
    }

    public void setCategory(ExpenseCategory category) {
        this.category = category;
    }


    public String getCustomCategory() {
        return customCategory;
    }

    public void setCustomCategory(String customCategory) {
        this.customCategory = customCategory;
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


    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}