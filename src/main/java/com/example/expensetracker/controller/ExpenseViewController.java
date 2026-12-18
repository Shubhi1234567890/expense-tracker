package com.example.expensetracker.controller;

import com.example.expensetracker.entity.ExpenseCategory;
import com.example.expensetracker.service.ExpenseService;
import com.example.expensetracker.dto.ExpenseResponseDTO;
import com.example.expensetracker.dto.ExpenseRequestDTO;
import com.example.expensetracker.exception.ExpenseNotFoundException;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.time.LocalDate;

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


    // DISPLAY DASHBOARD

    @GetMapping("/dashboard")
    public String dashboard(Model model) {

        List<ExpenseResponseDTO> expenses =
                service.getAllExpenses();

        model.addAttribute("expenses", expenses);

        model.addAttribute(
                "totalAmount",
                service.getTotalExpenses()
        );

        model.addAttribute(
                "totalTransactions",
                expenses.size()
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
            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            ExpenseResponseDTO existingExpense =
                    service.getExpenseById(id);

            ExpenseRequestDTO expense =
                    new ExpenseRequestDTO();

            expense.setTitle(existingExpense.getTitle());

            expense.setAmount(existingExpense.getAmount());

            expense.setCategory(existingExpense.getCategory());

            // POPULATE EXISTING CUSTOM CATEGORY

            expense.setCustomCategory(
                    existingExpense.getCustomCategory()
            );

            expense.setExpenseDate(
                    existingExpense.getExpenseDate()
            );

            expense.setDescription(
                    existingExpense.getDescription()
            );

            model.addAttribute("expense", expense);

            model.addAttribute("expenseId", id);

            return "edit-expense";

        } catch (ExpenseNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );

            return "redirect:/dashboard";
        }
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

        try {

            service.updateExpense(id, expense);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Expense updated successfully!"
            );

        } catch (ExpenseNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/dashboard";
    }


    // DELETE EXPENSE

    @PostMapping("/dashboard/delete/{id}")
    public String deleteExpense(
            @PathVariable("id") Long id,

            RedirectAttributes redirectAttributes) {

        try {

            service.deleteExpense(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Expense deleted successfully!"
            );

        } catch (ExpenseNotFoundException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/dashboard";
    }
}