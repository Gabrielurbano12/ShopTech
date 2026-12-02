package com.br.ShopTech.exceptionAlreadyExists;

public class ProductAlreadyExistsEx extends Exception {
    public ProductAlreadyExistsEx(String message) {
        super("Product Already Exists");
    }
}
