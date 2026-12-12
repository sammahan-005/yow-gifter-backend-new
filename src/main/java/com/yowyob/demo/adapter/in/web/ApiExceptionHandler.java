package com.yowyob.demo.adapter.in.web;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static Map<String, Object> body(HttpStatus status, String message,
            Map<String, String> details) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("success", false);
        payload.put("status", status.value());
        payload.put("error", status.getReasonPhrase());
        payload.put("message", message);
        if (details != null && !details.isEmpty()) payload.put("details", details);
        payload.put("timestamp", Instant.now().toString());
        return payload;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,
                "La requête est invalide.", fields));
    }

    @ExceptionHandler({MissingRequestHeaderException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, Object>> handleInput(Exception exception) {
        return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,
                "La requête est invalide.", null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,
                exception.getMessage(), null));
    }

    @ExceptionHandler(KernelApiException.class)
    public ResponseEntity<Map<String, Object>> handleKernel(KernelApiException exception) {
        HttpStatus status = HttpStatus.resolve(exception.status()) == null
                ? HttpStatus.BAD_GATEWAY : HttpStatus.valueOf(exception.status());
        LOGGER.warn("Appel Kernel en échec ({}) : {}", exception.status(), exception.getMessage());
        return ResponseEntity.status(status).body(body(status,
                "Le service Kernel a refusé la requête.", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception exception) {
        LOGGER.error("Erreur inattendue", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body(
                HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", null));
    }
}
