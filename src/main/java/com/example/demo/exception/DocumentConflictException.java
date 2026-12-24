package com.example.demo.exception;

public class DocumentConflictException
        extends RuntimeException {

    public DocumentConflictException(String message) {
        super(message);
    }
}