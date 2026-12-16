package com.shoppingcart.product.exception;

import com.shoppingcart.importexport.imports.exception.ImportException;
import com.shoppingcart.importexport.exports.exception.ExportException;
import com.shoppingcart.importexport.shared.FormatNotSupportedException;
import com.shoppingcart.product.dto.ProductServiceErrorResponse;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

@RestControllerAdvice
public class ProductServiceGlobalErrorHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "Resource not found", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleInvalidRequest(
            InvalidRequestException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Bad request", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleStorageError(
            StorageException exception,
            HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Storage error",
                "An error occurred while processing the image. Please try again.", request, Map.of());
    }

    @ExceptionHandler({
            ConflictException.class,
            DataIntegrityViolationException.class,
            OptimisticLockException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ProductServiceErrorResponse> handleConflict(
            Exception exception,
            HttpServletRequest request) {
        String detail = exception instanceof ConflictException
                ? exception.getMessage()
                : "The request conflicts with the current resource state.";
        return response(HttpStatus.CONFLICT, "Conflict", detail, request, Map.of());
    }

    @ExceptionHandler(ImportException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleImportError(
            ImportException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Import failed", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ExportException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleExportError(
            ExportException exception,
            HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Export failed", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(FormatNotSupportedException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleFormatNotSupported(
            FormatNotSupportedException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "Format not supported", exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleInvalidRequest(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return response(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                "One or more request fields are invalid.",
                request,
                errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProductServiceErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {
        Map<String, String> errors = new TreeMap<>();
        exception.getConstraintViolations().forEach(violation ->
                errors.put(violation.getPropertyPath().toString(), violation.getMessage()));
        return response(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                "One or more request parameters are invalid.",
                request,
                errors);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ProductServiceErrorResponse> handleMalformedRequest(
            Exception exception,
            HttpServletRequest request) {
        return response(
                HttpStatus.BAD_REQUEST,
                "Bad request",
                "The request body or parameters are invalid.",
                request,
                Map.of());
    }

    private ResponseEntity<ProductServiceErrorResponse> response(
            HttpStatus status,
            String title,
            String detail,
            HttpServletRequest request,
            Map<String, String> errors) {
        ProductServiceErrorResponse body = ProductServiceErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .title(title)
                .detail(detail)
                .path(request.getRequestURI())
                .errors(errors)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}