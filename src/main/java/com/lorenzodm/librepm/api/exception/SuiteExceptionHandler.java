package com.lorenzodm.librepm.api.exception;

import com.lorenzodm.librepm.api.controller.SuiteAdoptionController;
import com.lorenzodm.librepm.api.controller.SuiteApiController;
import com.lorenzodm.librepm.api.controller.SuiteSettingsController;
import com.lorenzodm.librepm.service.suite.SuiteException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

/** Errors of the suite routes in the contract's form, {@code {code, message}}. */
@RestControllerAdvice(assignableTypes = {SuiteApiController.class, SuiteSettingsController.class, SuiteAdoptionController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SuiteExceptionHandler {

    @ExceptionHandler(SuiteException.class)
    public ResponseEntity<Map<String, String>> suite(SuiteException e) {
        return ResponseEntity.status(e.status()).body(Map.of("code", e.code(), "message", e.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ResourceNotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("code", "SUITE_NOT_FOUND", "message", e.getMessage()));
    }

    @ExceptionHandler({BadRequestException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> badRequest(Exception e) {
        String message = e instanceof BadRequestException ? e.getMessage() : "Malformed request";
        return ResponseEntity.status(400).body(Map.of("code", "SUITE_REQUEST", "message", message));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Map<String, String>> forbidden(ForbiddenException e) {
        return ResponseEntity.status(403).body(Map.of("code", "SUITE_FORBIDDEN", "message", e.getMessage()));
    }
}
