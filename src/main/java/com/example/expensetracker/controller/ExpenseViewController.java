package com.example.expensetracker.controller;

import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.service.ExpenseService;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.dto.ExpenseRequestDTO;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Locale;

@Controller
public class ExpenseViewController {

    private final ExpenseService service;

    public ExpenseViewController(ExpenseService service) {
        this.service = service;
    }


    // PROVIDE ENUM CATEGORIES TO THYMELEAF

    @ModelAttribute("categories")
    public ExpenseCategory[] categories() {
        return ExpenseCategory.values();
    }


    // DISPLAY DASHBOARD WITH PAGINATION,
    // SORTING AND CATEGORY FILTERING

    @GetMapping("/dashboard")
    public String dashboard(

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "10")
            int size,

            @RequestParam(name = "category", defaultValue = "ALL")
            String category,

            Model model) {

        // Normalize selected category

        String selectedCategory = category.isBlank()
                ? "ALL"
                : category.trim().toUpperCase(Locale.ROOT);


        // Retrieve expenses with optional category filter

        Page<ExpenseResponseDTO> expensePage =
                service.getAllExpenses(
                    page,
                    size,
                    selectedCategory
                );


        // Redirect if the requested page no longer exists

        if (page > 0 && page >= expensePage.getTotalPages()) {

            int lastPage = Math.max(
                    0,
                    expensePage.getTotalPages() - 1
            );

            return "redirect:/dashboard?page="
                    + lastPage
                    + "&size=" + size
                    + "&category=" + selectedCategory;
        }


        // Expenses belonging to the current page

        model.addAttribute(
                "expenses",
                expensePage.getContent()
        );


        // Currently selected category

        model.addAttribute(
                "selectedCategory",
                selectedCategory
        );


        // Check whether category filtering is active

        model.addAttribute(
                "filterActive",
                !"ALL".equals(selectedCategory)
        );


        // Total amount for selected category
        // or all categories

        model.addAttribute(
                "totalAmount",
                service.getTotalExpenses(selectedCategory)
        );


        // Total transactions matching selected category
        // across all pages

        model.addAttribute(
                "totalTransactions",
                expensePage.getTotalElements()
        );


        // Category-wise spending summaries

        model.addAttribute(
                "categorySummaries",
                service.getCategorySummaries()
        );


        // Overall expense amount across all categories

        model.addAttribute(
                "overallTotalAmount",
                "ALL".equals(selectedCategory)
                    ? model.getAttribute("totalAmount")
                    : service.getTotalExpenses()
        );


        // Pagination information

        model.addAttribute(
                "currentPage",
                expensePage.getNumber()
        );

        model.addAttribute(
                "totalPages",
                expensePage.getTotalPages()
        );

        model.addAttribute(
                "pageSize",
                expensePage.getSize()
        );

        model.addAttribute(
                "hasPrevious",
                expensePage.hasPrevious()
        );

        model.addAttribute(
                "hasNext",
                expensePage.hasNext()
        );

        model.addAttribute(
                "startRecord",
                expensePage.isEmpty()
                    ? 0L
                    : (long) page * size + 1
        );

        model.addAttribute(
                "endRecord",
                expensePage.isEmpty()
                    ? 0L
                    : (long) page * size
                        + expensePage.getNumberOfElements()
        );

        return "dashboard";
    }


    // DISPLAY ADD EXPENSE FORM

    @GetMapping("/dashboard/add")
    public String showAddExpenseForm(Model model) {

        ExpenseRequestDTO expense =
                new ExpenseRequestDTO();

        expense.setExpenseDate(LocalDate.now());

        model.addAttribute("expense", expense);

        return "add-expense";
    }


    // SAVE NEW EXPENSE

    @PostMapping("/dashboard/add")
    public String addExpense(
            @Valid @ModelAttribute("expense")
            ExpenseRequestDTO expense,

            BindingResult bindingResult,

            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "add-expense";
        }

        service.addExpense(expense);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Expense added successfully!"
        );

        return "redirect:/dashboard";
    }


    // DISPLAY EDIT EXPENSE FORM

    @GetMapping("/dashboard/edit/{id}")
    public String showEditExpenseForm(
            @PathVariable("id") Long id,
            Model model) {

        ExpenseResponseDTO existingExpense =
                service.getExpenseById(id);

        ExpenseRequestDTO expense =
                new ExpenseRequestDTO();

        expense.setTitle(existingExpense.getTitle());

        expense.setAmount(existingExpense.getAmount());

        expense.setCategory(existingExpense.getCategory());

        expense.setCustomCategory(
                existingExpense.getCustomCategory()
        );

        expense.setExpenseDate(
                existingExpense.getExpenseDate()
        );

        expense.setDescription(
                existingExpense.getDescription()
        );

        // OPTIMISTIC LOCKING

        expense.setVersion(existingExpense.getVersion());

        model.addAttribute("expense", expense);

        model.addAttribute("expenseId", id);

        return "edit-expense";
    }


    // UPDATE EXISTING EXPENSE

    @PostMapping("/dashboard/edit/{id}")
    public String updateExpense(
            @PathVariable("id") Long id,

            @Valid @ModelAttribute("expense")
            ExpenseRequestDTO expense,

            BindingResult bindingResult,

            Model model,

            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            model.addAttribute("expenseId", id);

            return "edit-expense";
        }

        service.updateExpense(id, expense);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Expense updated successfully!"
        );

        return "redirect:/dashboard";
    }


    // DELETE EXPENSE

    @PostMapping("/dashboard/delete/{id}")
    public String deleteExpense(
            @PathVariable("id") Long id,

            RedirectAttributes redirectAttributes) {

        service.deleteExpense(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Expense deleted successfully!"
        );

        return "redirect:/dashboard";
    }
}