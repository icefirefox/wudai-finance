package com.wudaifinance.common.exception;

/** A request that passed bean validation but refers to something invalid (e.g. an unknown role code). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
