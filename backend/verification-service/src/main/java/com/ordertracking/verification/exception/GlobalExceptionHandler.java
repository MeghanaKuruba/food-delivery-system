package com.ordertracking.verification.exception;


import com.ordertracking.verification.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(
            MethodArgumentNotValidException exception) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        fieldErrors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.BAD_REQUEST.value());
        response.put("error", "Validation Failed");
        response.put("message", "One or more request fields are invalid.");
        response.put("fieldErrors", fieldErrors);

        return ResponseEntity.badRequest().body(response);
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Invalid Request", ex.getMessage(), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Invalid Request", ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidDocumentStatusTransitionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDocumentStatusTransitionException(
            InvalidDocumentStatusTransitionException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Invalid Document Status Transition", ex.getMessage(), request);
    }

    @ExceptionHandler(VerificationApplicationNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVerificationApplicationNotFoundException(
            VerificationApplicationNotFoundException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, "Verification Application Not Found", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateVerificationDocumentException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateVerificationDocumentException(
            DuplicateVerificationDocumentException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Verification Document", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicatePanRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicatePanRegistryRecordException(
            DuplicatePanRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock PAN Registry Record", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateGstRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateGstRegistryRecordException(
            DuplicateGstRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock GST Registry Record", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateFssaiRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateFssaiRegistryRecordException(
            DuplicateFssaiRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock FSSAI Registry Record", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateVehicleRcRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateVehicleRcRegistryRecordException(
            DuplicateVehicleRcRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock Vehicle RC Registry Record", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateVehicleInsuranceRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateVehicleInsuranceRegistryRecordException(
            DuplicateVehicleInsuranceRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock Vehicle Insurance Registry Record", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateDrivingLicenseRegistryRecordException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateDrivingLicenseRegistryRecordException(
            DuplicateDrivingLicenseRegistryRecordException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.CONFLICT, "Duplicate Mock Driving License Registry Record", ex.getMessage(), request);
    }


    @ExceptionHandler(VerificationDocumentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVerificationDocumentNotFoundException(
            VerificationDocumentNotFoundException ex, HttpServletRequest request) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, "Verification Document Not Found", ex.getMessage(), request);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(
            HttpStatus status, String error, String message, HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                request.getRequestURI()
        );
        return new ResponseEntity<>(errorResponse, status);
    }
}

