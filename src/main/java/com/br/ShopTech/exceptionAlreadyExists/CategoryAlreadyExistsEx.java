package com.br.ShopTech.exceptionAlreadyExists;

public class CategoryAlreadyExistsEx extends Exception {
    public CategoryAlreadyExistsEx(String message) {
        super("Category already exists");
    }
}
