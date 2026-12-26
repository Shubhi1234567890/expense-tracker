package com.example.expensetracker.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class WebExceptionHandlerTest {

    private WebExceptionHandler handler;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        handler = new WebExceptionHandler();

        response = new MockHttpServletResponse();
    }


    @Test
    void shouldReturn500ErrorPage() {

        RuntimeException exception =
                new RuntimeException("Database connection failed");

        ModelAndView view =
                handler.handleGeneralException(exception, response);

        assertEquals("error/500", view.getViewName());

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                view.getStatus()
        );

        assertEquals(
                "Something went wrong. Please try again.",
                view.getModel().get("message")
        );
    }


    @Test
    void shouldNotExposeInternalErrorDetails() {

        RuntimeException exception =
                new RuntimeException("Internal database details");

        ModelAndView view =
                handler.handleGeneralException(exception, response);

        String message =
                (String) view.getModel().get("message");

        assertNotNull(message);

        assertFalse(
                message.contains("Internal database details")
        );
    }


    @Test
    void shouldPreserveForbiddenStatus() {

        ResponseStatusException exception =
                new ResponseStatusException(HttpStatus.FORBIDDEN);

        ModelAndView view =
                handler.handleSpringException(exception, response);

        assertEquals("error/general", view.getViewName());

        assertEquals(
                HttpStatus.FORBIDDEN,
                view.getStatus()
        );

        assertEquals(403, view.getModel().get("status"));
    }


    @Test
    void shouldPreserveServiceUnavailableStatus() {

        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE
                );

        ModelAndView view =
                handler.handleSpringException(exception, response);

        assertEquals("error/general", view.getViewName());

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                view.getStatus()
        );

        assertEquals(503, view.getModel().get("status"));
    }


    @Test
    void shouldReturn404ErrorPage() {

        ExpenseNotFoundException exception =
                new ExpenseNotFoundException("Expense not found");

        ModelAndView view =
                handler.handleExpenseNotFound(exception);

        assertEquals("error/404", view.getViewName());

        assertEquals(
                HttpStatus.NOT_FOUND,
                view.getStatus()
        );
    }


    @Test
    void shouldReturn400ErrorPage() {

        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid input");

        ModelAndView view =
                handler.handleInvalidArgument(exception);

        assertEquals("error/400", view.getViewName());

        assertEquals(
                HttpStatus.BAD_REQUEST,
                view.getStatus()
        );
    }


    @Test
    void shouldReturn409ErrorPage() {

        ConcurrentExpenseUpdateException exception =
                new ConcurrentExpenseUpdateException(
                        "Concurrent update detected"
                );

        ModelAndView view =
                handler.handleConcurrentUpdate(exception);

        assertEquals("error/409", view.getViewName());

        assertEquals(
                HttpStatus.CONFLICT,
                view.getStatus()
        );
    }


    // NEW TEST: INVALID EXPENSE BUSINESS OPERATION

    @Test
    void shouldReturn400ForInvalidExpense() {

        InvalidExpenseException exception =
                new InvalidExpenseException(
                        "Expense version is required for updating"
                );

        ModelAndView view =
                handler.handleInvalidExpense(exception);

        assertNotNull(view);

        assertEquals(
                "error/400",
                view.getViewName()
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                view.getStatus()
        );

        assertEquals(
                "Expense version is required for updating",
                view.getModel().get("message")
        );
    }
}