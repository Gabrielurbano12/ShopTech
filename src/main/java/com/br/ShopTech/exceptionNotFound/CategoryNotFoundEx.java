package com.br.ShopTech.exceptionNotFound;

public class CategoryNotFoundEx extends Exception {
    public CategoryNotFoundEx(String message) {
        super("Category not found");
    }
}
