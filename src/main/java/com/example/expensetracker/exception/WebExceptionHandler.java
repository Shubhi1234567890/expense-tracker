package com.example.expensetracker.exception;

import com.example.expensetracker.controller.ExpenseViewController;

import jakarta.validation.ConstraintViolationException;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.dao.OptimisticLockingFailureException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Collectors;

@ControllerAdvice(
    assignableTypes = ExpenseViewController.class
)
public class WebExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(WebExceptionHandler.class);


    // 404 - EXPENSE NOT FOUND

    @ExceptionHandler(ExpenseNotFoundException.class)
    public ModelAndView handleExpenseNotFound(
            ExpenseNotFoundException ex) {

        ModelAndView view = new ModelAndView("error/404");

        view.addObject("message", ex.getMessage());

        view.setStatus(HttpStatus.NOT_FOUND);

        return view;
    }


    // 400 - INVALID ARGUMENT

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleInvalidArgument(
            IllegalArgumentException ex) {

        ModelAndView view = new ModelAndView("error/400");

        view.addObject("message", ex.getMessage());

        view.setStatus(HttpStatus.BAD_REQUEST);

        return view;
    }


    // 400 - SERVICE LEVEL VALIDATION ERROR

    @ExceptionHandler(ConstraintViolationException.class)
    public ModelAndView handleConstraintViolation(
            ConstraintViolationException ex) {

        ModelAndView view = new ModelAndView("error/400");

        String message = ex.getConstraintViolations()
                .stream()
                .map(violation -> violation.getMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));

        view.addObject("message", message);

        view.setStatus(HttpStatus.BAD_REQUEST);

        return view;
    }


    // 400 - INVALID ID FORMAT

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        ModelAndView view = new ModelAndView("error/400");

        view.addObject(
            "message",
            "Invalid value provided for " + ex.getName()
        );

        view.setStatus(HttpStatus.BAD_REQUEST);

        return view;
    }


    // 409 - CONCURRENT UPDATE CONFLICT

    @ExceptionHandler({
        ConcurrentExpenseUpdateException.class,
        OptimisticLockingFailureException.class
    })
    public ModelAndView handleConcurrentUpdate(
            Exception ex) {

        ModelAndView view = new ModelAndView("error/409");

        view.addObject(
            "message",
            "This expense has already been modified. "
            + "Please reload the latest expense and try again."
        );

        view.setStatus(HttpStatus.CONFLICT);

        return view;
    }


    // 500 - UNEXPECTED SERVER ERROR

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGeneralException(
            Exception ex) {

        logger.error("Unexpected web application error", ex);

        ModelAndView view = new ModelAndView("error/500");

        view.addObject(
            "message",
            "Something went wrong. Please try again."
        );

        view.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        return view;
    }
}