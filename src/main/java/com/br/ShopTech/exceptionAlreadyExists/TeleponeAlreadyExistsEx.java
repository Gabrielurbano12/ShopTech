package com.br.ShopTech.exceptionAlreadyExists;

public class TeleponeAlreadyExistsEx extends Exception {
    public TeleponeAlreadyExistsEx(String message) {
        super("Telepone already exists");
    }
}
