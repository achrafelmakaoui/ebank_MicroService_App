package com.elmakaoui.creditservice.exceptions;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return Map.of("status", 400, "errors", errors);
    }

    @ExceptionHandler(CreditRequestNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleNotFound(CreditRequestNotFoundException ex) {
        return Map.of("status", 404, "error", ex.getMessage());
    }

    @ExceptionHandler(InvalidLinkCodeException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleInvalidLinkCode(InvalidLinkCodeException ex) {
        return Map.of("status", 404, "error", ex.getMessage());
    }

    @ExceptionHandler(DiscordAlreadyLinkedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> handleAlreadyLinked(DiscordAlreadyLinkedException ex) {
        return Map.of("status", 409, "error", ex.getMessage());
    }

    // two requests at the same time: the unique columns refused the second one
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> handleDataConflict(DataIntegrityViolationException ex) {
        return Map.of("status", 409, "error", "Conflict with existing data, please try again");
    }

    @ExceptionHandler({InvalidDecisionException.class, InvalidPeriodException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleBadRequest(RuntimeException ex) {
        return Map.of("status", 400, "error", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return Map.of("status", 400, "error", "Invalid value for '" + ex.getName() + "'");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleUnreadable(HttpMessageNotReadableException ex) {
        return Map.of("status", 400, "error", "Malformed request body");
    }

    @ExceptionHandler({CreditRequestAlreadyDecidedException.class, ObjectOptimisticLockingFailureException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> handleConflict(RuntimeException ex) {
        String message = ex instanceof CreditRequestAlreadyDecidedException
                ? ex.getMessage()
                : "Credit request was decided by someone else, reload it";
        return Map.of("status", 409, "error", message);
    }
}
