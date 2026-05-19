package com.example.freddownloader;

public class FredException extends Exception {
    public FredException(String message) {
        super(message);
    }

    public FredException(String message, Throwable cause) {
        super(message, cause);
    }
}
