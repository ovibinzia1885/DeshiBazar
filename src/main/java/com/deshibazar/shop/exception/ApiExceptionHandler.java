package com.deshibazar.shop.exception;

import com.deshibazar.shop.dto.Views.ErrorView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every error reaches the browser as an ErrorView, without technical details. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<Object> shop(ShopException e) {
        Map<String, String> fields = e.getField() == null ? Map.of() : Map.of(e.getField(), e.getMessage());
        return error(HttpStatus.BAD_REQUEST, e.getMessage(), fields);
    }

    @ExceptionHandler
    ResponseEntity<Object> notFound(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "We could not find this", Map.of());
    }

    @ExceptionHandler
    ResponseEntity<Object> tooOften(TooManyRequestsException e) {
        return error(HttpStatus.TOO_MANY_REQUESTS, e.getMessage(), Map.of());
    }

    @ExceptionHandler
    ResponseEntity<Object> conflict(DataIntegrityViolationException e) {
        LOG.warn("Conflicting change: {}", e.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "This was changed at the same moment. Please try again.", Map.of());
    }

    @ExceptionHandler
    ResponseEntity<Object> unexpected(Exception e) throws Exception {
        if (e instanceof AccessDeniedException) {
            throw e;
        }
        LOG.error("Unexpected error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side. Please try again.", Map.of());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        // variants[2].stock is shown at the variants field.
        e.getBindingResult().getFieldErrors().forEach(f ->
                fields.putIfAbsent(f.getField().replaceAll("[\\[.].*", ""), f.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, "Please check the form", fields);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 404 -> "We could not find this";
            case 413 -> "The images are too large";
            default -> "We could not understand this request";
        };
        return error(status, message, Map.of());
    }

    private static ResponseEntity<Object> error(HttpStatusCode status, String message, Map<String, String> fields) {
        return ResponseEntity.status(status).body(new ErrorView(message, fields));
    }
}
