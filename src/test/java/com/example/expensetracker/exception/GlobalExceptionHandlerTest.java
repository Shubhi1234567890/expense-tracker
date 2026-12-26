package com.example.expensetracker.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest();
        request.setRequestURI("/expenses");
    }


    @Test
    void shouldReturn500ForUnexpectedException() {

        RuntimeException exception =
                new RuntimeException("Database connection failed");

        ResponseEntity<ErrorResponse> response =
                handler.handleGeneralException(exception, request);

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(500, response.getBody().getStatus());

        assertEquals(
                "Something went wrong. Please try again.",
                response.getBody().getMessage()
        );

        assertEquals(
                "/expenses",
                response.getBody().getPath()
        );
    }


    @Test
    void shouldNotExposeInternalErrorDetails() {

        RuntimeException exception =
                new RuntimeException("Internal database details");

        ResponseEntity<ErrorResponse> response =
                handler.handleGeneralException(exception, request);

        assertNotNull(response.getBody());

        assertFalse(
                response.getBody().getMessage()
                        .contains("Internal database details")
        );
    }


    @Test
    void shouldPreserveForbiddenStatus() {

        ResponseStatusException exception =
                new ResponseStatusException(HttpStatus.FORBIDDEN);

        ResponseEntity<ErrorResponse> response =
                handler.handleSpringException(exception, request);

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(403, response.getBody().getStatus());
    }


    @Test
    void shouldPreserveServiceUnavailableStatus() {

        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleSpringException(exception, request);

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(503, response.getBody().getStatus());
    }


    @Test
    void shouldReturn404ForExpenseNotFound() {

        ExpenseNotFoundException exception =
                new ExpenseNotFoundException("Expense not found");

        ResponseEntity<ErrorResponse> response =
                handler.handleExpenseNotFound(exception, request);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );
    }


    @Test
    void shouldReturn400ForInvalidArgument() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid input");

        ResponseEntity<ErrorResponse> response =
                handler.handleIllegalArgument(exception, request);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );
    }


    @Test
    void shouldReturn409ForConcurrentUpdate() {

        ConcurrentExpenseUpdateException exception =
                new ConcurrentExpenseUpdateException(
                        "Concurrent update detected"
                );

        ResponseEntity<ErrorResponse> response =
                handler.handleConcurrentUpdate(exception, request);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );
    }


    // NEW TEST: INVALID EXPENSE BUSINESS OPERATION

    @Test
    void shouldReturn400ForInvalidExpense() {

        InvalidExpenseException exception =
                new InvalidExpenseException(
                        "Expense version is required for updating"
                );

        request.setRequestURI("/expenses/1");

        ResponseEntity<ErrorResponse> response =
                handler.handleInvalidExpense(exception, request);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                400,
                response.getBody().getStatus()
        );

        assertEquals(
                "Expense version is required for updating",
                response.getBody().getMessage()
        );

        assertEquals(
                "/expenses/1",
                response.getBody().getPath()
        );

        assertNotNull(response.getBody().getTimestamp());

        assertNull(response.getBody().getErrors());
    }
}