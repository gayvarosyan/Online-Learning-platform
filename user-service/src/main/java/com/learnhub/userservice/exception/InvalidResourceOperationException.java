package com.learnhub.userservice.exception;

public class InvalidResourceOperationException extends RuntimeException {

    public InvalidResourceOperationException(String message) {
        super(message);
    }
}
