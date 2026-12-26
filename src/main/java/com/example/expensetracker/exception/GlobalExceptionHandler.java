package com.example.expensetracker.exception;

import com.example.expensetracker.controller.ExpenseController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice(
        assignableTypes = ExpenseController.class
)
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);


    // 404 - EXPENSE NOT FOUND

    @ExceptionHandler(ExpenseNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleExpenseNotFound(
            ExpenseNotFoundException ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage(),
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(response);
    }


    // 400 - INVALID EXPENSE BUSINESS OPERATION

    @ExceptionHandler(InvalidExpenseException.class)
    public ResponseEntity<ErrorResponse> handleInvalidExpense(
            InvalidExpenseException ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage(),
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 400 - INVALID ARGUMENT

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage(),
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 400 - CONTROLLER LEVEL VALIDATION

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new HashMap<>();

        for (FieldError error :
                ex.getBindingResult().getFieldErrors()) {

            errors.putIfAbsent(
                    error.getField(),
                    error.getDefaultMessage()
            );
        }

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Validation failed",
                request.getRequestURI(),
                errors
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 400 - SERVICE LEVEL VALIDATION

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new HashMap<>();

        ex.getConstraintViolations().forEach(violation -> {

            String propertyPath =
                    violation.getPropertyPath().toString();

            errors.putIfAbsent(
                    propertyPath,
                    violation.getMessage()
            );
        });

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Validation failed",
                request.getRequestURI(),
                errors
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 400 - INVALID JSON OR DATA FORMAT

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidJSON(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid request body or data format",
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 400 - INVALID URL PARAMETER

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid value for parameter: " + ex.getName(),
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .badRequest()
                .body(response);
    }


    // 409 - CONCURRENT UPDATE CONFLICT

    @ExceptionHandler({
            ConcurrentExpenseUpdateException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ErrorResponse> handleConcurrentUpdate(
            Exception ex,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "This expense has already been modified. "
                + "Please reload and try again.",
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }


    // HANDLE SPRING HTTP STATUS EXCEPTIONS

    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ErrorResponse> handleSpringException(
            ErrorResponseException ex,
            HttpServletRequest request) {

        return buildSpringErrorResponse(ex, request);
    }


    // FALLBACK - UNEXPECTED EXCEPTIONS

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(
            Exception ex,
            HttpServletRequest request) {

        if (ex instanceof org.springframework.web.ErrorResponse springError) {

            return buildSpringErrorResponse(springError, request);
        }

        logger.error(
                "Unexpected REST API error",
                ex
        );

        ErrorResponse response = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Something went wrong. Please try again.",
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }


    // BUILD RESPONSE WHILE PRESERVING SPRING HTTP STATUS

    private ResponseEntity<ErrorResponse> buildSpringErrorResponse(
            org.springframework.web.ErrorResponse springError,
            HttpServletRequest request) {

        HttpStatusCode status = springError.getStatusCode();

        String message;

        if (status.is5xxServerError()) {

            logger.error(
                    "Spring MVC server error: {}",
                    status.value()
            );

            message = "Something went wrong. Please try again.";

        } else {

            HttpStatus httpStatus =
                    HttpStatus.resolve(status.value());

            message = httpStatus != null
                    ? httpStatus.getReasonPhrase()
                    : "Request could not be processed";
        }

        ErrorResponse response = new ErrorResponse(
                status.value(),
                message,
                request.getRequestURI(),
                null
        );

        return ResponseEntity
                .status(status)
                .headers(springError.getHeaders())
                .body(response);
    }
}