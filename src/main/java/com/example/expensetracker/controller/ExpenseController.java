package com.example.expensetracker.controller;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.service.ExpenseService;
import com.example.expensetracker.repository.ExpenseRepository;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/expenses")
public class ExpenseController {

    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }


    // CREATE WITH DTO VALIDATION

    @PostMapping
    public ResponseEntity<ExpenseResponseDTO> addExpense(
            @Valid @RequestBody ExpenseRequestDTO request) {

        ExpenseResponseDTO response =
                service.addExpense(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // READ ALL WITH PAGINATION, SORTING AND CATEGORY FILTER

    @GetMapping
    public PagedModel<ExpenseResponseDTO> getAllExpenses(
            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "10")
            int size,

            @RequestParam(name = "category", defaultValue = "ALL")
            String category) {

        Page<ExpenseResponseDTO> expenses =
                service.getAllExpenses(page, size, category);

        return new PagedModel<>(expenses);
    }


    // READ BY ID

    @GetMapping("/{id}")
    public ExpenseResponseDTO getExpenseById(
            @PathVariable("id") Long id) {

        return service.getExpenseById(id);
    }


    // UPDATE WITH DTO VALIDATION

    @PutMapping("/{id}")
    public ExpenseResponseDTO updateExpense(
            @PathVariable("id") Long id,
            @Valid @RequestBody ExpenseRequestDTO request) {

        return service.updateExpense(id, request);
    }


    // DELETE

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(
            @PathVariable("id") Long id) {

        service.deleteExpense(id);

        return ResponseEntity.noContent().build();
    }


    // EXISTING FILTER BY CATEGORY

    @GetMapping("/category/{category}")
    public List<ExpenseResponseDTO> getExpensesByCategory(
            @PathVariable("category") String category) {

        return service.getExpensesByCategory(category);
    }


    // FILTER BY CATEGORY WITH PAGINATION

    @GetMapping("/category/{category}/paged")
    public PagedModel<ExpenseResponseDTO>
            getPaginatedExpensesByCategory(

            @PathVariable("category")
            String category,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "10")
            int size) {

        Page<ExpenseResponseDTO> expenses =
                service.getExpensesByCategory(
                    category,
                    page,
                    size
                );

        return new PagedModel<>(expenses);
    }


    // TOTAL EXPENSES WITH OPTIONAL CATEGORY FILTER

    @GetMapping("/total")
    public BigDecimal getTotalExpenses(

            @RequestParam(name = "category", defaultValue = "ALL")
            String category) {

        return service.getTotalExpenses(category);
    }


    // TOTAL TRANSACTIONS WITH OPTIONAL CATEGORY FILTER

    @GetMapping("/count")
    public long getTotalTransactions(

            @RequestParam(name = "category", defaultValue = "ALL")
            String category) {

        return service.getTotalTransactions(category);
    }


    // CATEGORY-WISE EXPENSE SUMMARIES

    @GetMapping("/summary")
    public List<ExpenseRepository.CategorySummary>
            getCategorySummaries() {

        return service.getCategorySummaries();
    }
}