package com.example.expensetracker.exception;

import com.example.expensetracker.controller.ExpenseViewController;

import jakarta.validation.ConstraintViolationException;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.ErrorResponseException;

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


    // 400 - INVALID EXPENSE BUSINESS OPERATION

    @ExceptionHandler(InvalidExpenseException.class)
    public ModelAndView handleInvalidExpense(
            InvalidExpenseException ex) {

        ModelAndView view = new ModelAndView("error/400");

        view.addObject("message", ex.getMessage());

        view.setStatus(HttpStatus.BAD_REQUEST);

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


    // HANDLE SPRING HTTP STATUS EXCEPTIONS

    @ExceptionHandler(ErrorResponseException.class)
    public ModelAndView handleSpringException(
            ErrorResponseException ex,
            jakarta.servlet.http.HttpServletResponse response) {

        return buildSpringErrorView(ex, response);
    }


    // FALLBACK - UNEXPECTED SERVER ERRORS

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGeneralException(
            Exception ex,
            jakarta.servlet.http.HttpServletResponse response) {

        // Preserve status codes for known Spring errors
        if (ex instanceof org.springframework.web.ErrorResponse springError) {

            return buildSpringErrorView(springError, response);
        }

        // Log unexpected exceptions internally
        logger.error("Unexpected web application error", ex);

        ModelAndView view = new ModelAndView("error/500");

        view.addObject(
            "message",
            "Something went wrong. Please try again."
        );

        view.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        return view;
    }


    // BUILD ERROR VIEW WHILE PRESERVING HTTP STATUS

    private ModelAndView buildSpringErrorView(
            org.springframework.web.ErrorResponse springError,
            jakarta.servlet.http.HttpServletResponse response) {

        HttpStatusCode status = springError.getStatusCode();

        // Preserve Spring HTTP response headers
        springError.getHeaders().forEach((name, values) ->
            values.forEach(value ->
                response.addHeader(name, value)
            )
        );

        String viewName;
        String message;

        if (status.value() == 400) {

            viewName = "error/400";
            message = "Invalid request.";

        } else if (status.value() == 404) {

            viewName = "error/404";
            message = "The requested resource was not found.";

        } else if (status.value() == 409) {

            viewName = "error/409";
            message = "The request conflicts with the current data.";

        } else if (status.value() == 500) {

            viewName = "error/500";
            message = "Something went wrong. Please try again.";

        } else {

            viewName = "error/general";

            HttpStatus httpStatus =
                    HttpStatus.resolve(status.value());

            message = status.is5xxServerError()
                    ? "Something went wrong. Please try again."
                    : httpStatus != null
                        ? httpStatus.getReasonPhrase()
                        : "Request could not be processed";
        }

        if (status.is5xxServerError()) {

            logger.error(
                "Spring MVC server error: {}",
                status.value()
            );
        }

        ModelAndView view = new ModelAndView(viewName);

        view.addObject("message", message);

        view.addObject("status", status.value());

        view.setStatus(status);

        return view;
    }
}