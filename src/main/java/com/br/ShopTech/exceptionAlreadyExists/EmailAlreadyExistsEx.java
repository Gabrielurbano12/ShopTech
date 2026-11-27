package com.br.ShopTech.exceptionAlreadyExists;

public class EmailAlreadyExistsEx extends Exception {
    public EmailAlreadyExistsEx(String message) {
        super("Email already exists");
    }
}
