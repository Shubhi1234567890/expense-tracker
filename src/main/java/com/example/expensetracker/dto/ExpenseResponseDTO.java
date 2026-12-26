package com.example.expensetracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.expensetracker.entity.ExpenseCategory;

public class ExpenseResponseDTO {

    private Long id;
    private String title;
    private BigDecimal amount;
    private ExpenseCategory category;
    private String customCategory;
    private LocalDate expenseDate;
    private String description;

    // OPTIMISTIC LOCKING
    private Long version;

    public ExpenseResponseDTO(
            Long id,
            String title,
            BigDecimal amount,
            ExpenseCategory category,
            String customCategory,
            LocalDate expenseDate,
            String description) {

        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.customCategory = customCategory;
        this.expenseDate = expenseDate;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public String getCustomCategory() {
        return customCategory;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public String getDescription() {
        return description;
    }

    // VERSION GETTER AND SETTER

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}