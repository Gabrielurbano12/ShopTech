package com.br.ShopTech.exception;

public class TeleponeAlreadyExistsEx extends Exception {
    public TeleponeAlreadyExistsEx(String message) {
        super("Telepone already exists");
    }
}
