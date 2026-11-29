package com.example.gamecalendar.common;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex, WebRequest request) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiError(
                        Instant.now(),
                        ex.getStatus().value(),
                        ex.getCode(),                       // error
                        ex.getMessage(),                    // message
                        request.getDescription(false).replace("uri=", ""), // path
                        List.of()                           // details
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex, WebRequest request) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.toList());

        return ResponseEntity.badRequest()
                .body(new ApiError(
                        Instant.now(),
                        400,
                        "VALIDATION_FAILED",
                        "Validation failed",
                        request.getDescription(false).replace("uri=", ""),
                        details
                ));
    }
}