package com.br.ShopTech.exception;

public class UserNotFoundEx extends Exception {
    public UserNotFoundEx(String message) {
        super("User not found");
    }

}
