package com.ordertracking.verification.exception;

public class DuplicatePanRegistryRecordException extends RuntimeException {
    public DuplicatePanRegistryRecordException(String message) {
        super(message);
    }
}