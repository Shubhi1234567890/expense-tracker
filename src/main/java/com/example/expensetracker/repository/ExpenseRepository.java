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
import java.util.Optional;

@Repository
public interface ExpenseRepository
        extends JpaRepository<Expense, Long> {

    // RETRIEVE ALL EXPENSES OF A PARTICULAR USER

    List<Expense> findByUserId(Long userId);


    // RETRIEVE USER EXPENSES WITH PAGINATION

    Page<Expense> findByUserId(
            Long userId,
            Pageable pageable
    );


    // RETRIEVE A SPECIFIC EXPENSE BELONGING TO A USER

    Optional<Expense> findByIdAndUserId(
            Long id,
            Long userId
    );


    // FILTER USER EXPENSES BY CATEGORY

    List<Expense> findByUserIdAndCategory(
            Long userId,
            ExpenseCategory category
    );


    // FILTER USER EXPENSES BY CATEGORY WITH PAGINATION

    Page<Expense> findByUserIdAndCategory(
            Long userId,
            ExpenseCategory category,
            Pageable pageable
    );


    // CALCULATE TOTAL EXPENSES OF A USER

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.user.id = :userId
        """)
    BigDecimal calculateTotalExpenses(
            @Param("userId") Long userId
    );


    // CALCULATE USER EXPENSES FOR SELECTED CATEGORY

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.user.id = :userId
        AND e.category = :category
        """)
    BigDecimal calculateTotalExpensesByCategory(
            @Param("userId") Long userId,
            @Param("category") ExpenseCategory category
    );


    // COUNT TOTAL TRANSACTIONS OF A USER

    long countByUserId(Long userId);


    // COUNT USER TRANSACTIONS FOR SELECTED CATEGORY

    long countByUserIdAndCategory(
            Long userId,
            ExpenseCategory category
    );


    // RETRIEVE USER-SPECIFIC CATEGORY SUMMARIES

    @Query("""
        SELECT e.category AS category,
               SUM(e.amount) AS totalAmount,
               COUNT(e) AS transactionCount
        FROM Expense e
        WHERE e.user.id = :userId
        GROUP BY e.category
        ORDER BY SUM(e.amount) DESC, e.category ASC
        """)
    List<CategorySummary> findCategorySummaries(
            @Param("userId") Long userId
    );


    // PROJECTION FOR CATEGORY SUMMARY

    interface CategorySummary {

        ExpenseCategory getCategory();

        BigDecimal getTotalAmount();

        Long getTransactionCount();
    }
}