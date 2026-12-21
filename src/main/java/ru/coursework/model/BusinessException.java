package ru.coursework.model;

import java.io.Serializable;

public class BusinessException extends Exception implements Serializable {
    public BusinessException(String message) {
        super(message);
    }
}
