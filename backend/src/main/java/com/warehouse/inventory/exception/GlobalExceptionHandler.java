package com.warehouse.inventory.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.warehouse.inventory.dto.ApiErrorResponse;
import com.warehouse.inventory.entity.TransferStatus;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return createError(HttpStatus.NOT_FOUND, ex.getMessage(), new LinkedHashMap<>());
    }

    @ExceptionHandler({DuplicateResourceException.class, ResourceConflictException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException ex) {
        return createError(HttpStatus.CONFLICT, ex.getMessage(), new LinkedHashMap<>());
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessValidation(BusinessValidationException ex) {
        return createError(HttpStatus.BAD_REQUEST, ex.getMessage(), new LinkedHashMap<>(ex.getFieldErrors()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        String summary = fieldErrors.isEmpty()
                ? "Validation failed"
                : fieldErrors.values().iterator().next();
        return createError(HttpStatus.BAD_REQUEST, summary, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String fullPath = violation.getPropertyPath().toString();
            String fieldName = fullPath.contains(".") ? fullPath.substring(fullPath.lastIndexOf('.') + 1) : fullPath;
            fieldErrors.putIfAbsent(fieldName, violation.getMessage());
        });
        String summary = fieldErrors.isEmpty()
                ? "Request parameter constraint violated"
                : fieldErrors.values().iterator().next();
        return createError(HttpStatus.BAD_REQUEST, summary, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        String message = "Malformed JSON request";

        if (ex.getCause() instanceof InvalidFormatException invalidFormat) {
            String field = invalidFormat.getPath().isEmpty()
                    ? null
                    : invalidFormat.getPath().get(invalidFormat.getPath().size() - 1).getFieldName();

            if (TransferStatus.class.equals(invalidFormat.getTargetType())) {
                message = "Invalid transfer status. Allowed values: PENDING, COMPLETED, CANCELLED";
            } else if (LocalDate.class.equals(invalidFormat.getTargetType())) {
                message = "Invalid date format. Expected YYYY-MM-DD";
            } else if (field != null) {
                message = "Invalid value provided for " + field;
            }
            if (field != null) {
                fieldErrors.put(field, message);
            }
        }
        return createError(HttpStatus.BAD_REQUEST, message, fieldErrors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        String message = "Invalid value for parameter '" + ex.getName() + "'";
        fieldErrors.put(ex.getName(), message);
        return createError(HttpStatus.BAD_REQUEST, message, fieldErrors);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        String rootMsg = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
        String message = "Database constraint violation prevented saving the record";
        if (rootMsg != null) {
            String lower = rootMsg.toLowerCase();
            if (lower.contains("duplicate")) {
                message = "Duplicate code or movement number already exists";
            } else if (lower.contains("foreign key") || lower.contains("reference") || lower.contains("restrict")) {
                message = "Record cannot be modified or deleted because it is referenced by stock movements";
            }
        }
        return createError(HttpStatus.CONFLICT, message, new LinkedHashMap<>());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(Exception ex) {
        return createError(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected server error occurred", new LinkedHashMap<>());
    }

    private ResponseEntity<ApiErrorResponse> createError(
            HttpStatus status,
            String message,
            Map<String, String> fieldErrors) {
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(status.value(), status.getReasonPhrase(), message, fieldErrors));
    }
}
