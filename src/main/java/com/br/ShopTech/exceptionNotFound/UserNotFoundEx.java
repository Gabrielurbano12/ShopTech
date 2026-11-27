package com.br.ShopTech.exceptionNotFound;

public class UserNotFoundEx extends Exception {
    public UserNotFoundEx(String message) {
        super("User not found");
    }

}
