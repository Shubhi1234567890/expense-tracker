package com.example.expensetracker.controller;

import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.service.ExpenseService;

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


    // READ ALL WITH PAGINATION AND SORTING

    @GetMapping
    public PagedModel<ExpenseResponseDTO> getAllExpenses(
            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "10")
            int size) {

        Page<ExpenseResponseDTO> expenses =
                service.getAllExpenses(page, size);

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


    // FILTER BY CATEGORY

    @GetMapping("/category/{category}")
    public List<ExpenseResponseDTO> getExpensesByCategory(
            @PathVariable("category") String category) {

        return service.getExpensesByCategory(category);
    }


    // TOTAL EXPENSES

    @GetMapping("/total")
    public BigDecimal getTotalExpenses() {

        return service.getTotalExpenses();
    }
}