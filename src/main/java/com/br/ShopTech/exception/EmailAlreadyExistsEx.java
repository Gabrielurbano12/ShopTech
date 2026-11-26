package com.br.ShopTech.exception;

public class EmailAlreadyExistsEx extends Exception {
    public EmailAlreadyExistsEx(String message) {
        super("Email already exists");
    }
}
