package com.example.expensetracker.repository;

import com.example.expensetracker.entity.Expense;
import com.example.expensetracker.entity.ExpenseCategory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ExpenseRepository
        extends JpaRepository<Expense, Long> {

    // FILTER EXPENSES BY CATEGORY

    List<Expense> findByCategory(ExpenseCategory category);


    // FILTER EXPENSES BY CATEGORY WITH PAGINATION

    Page<Expense> findByCategory(
            ExpenseCategory category,
            Pageable pageable
    );


    // CALCULATE TOTAL EXPENSES DIRECTLY IN DATABASE

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e")
    BigDecimal calculateTotalExpenses();


    // CALCULATE TOTAL EXPENSES FOR SELECTED CATEGORY

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.category = :category
        """)
    BigDecimal calculateTotalExpensesByCategory(
            @Param("category") ExpenseCategory category
    );


    // COUNT TRANSACTIONS FOR SELECTED CATEGORY

    long countByCategory(ExpenseCategory category);


    // RETRIEVE CATEGORY-WISE EXPENSE SUMMARIES

    @Query("""
        SELECT e.category AS category,
               SUM(e.amount) AS totalAmount,
               COUNT(e) AS transactionCount
        FROM Expense e
        GROUP BY e.category
        ORDER BY SUM(e.amount) DESC, e.category ASC
        """)
    List<CategorySummary> findCategorySummaries();


    // PROJECTION FOR CATEGORY SUMMARY

    interface CategorySummary {

        ExpenseCategory getCategory();

        BigDecimal getTotalAmount();

        Long getTransactionCount();
    }
}