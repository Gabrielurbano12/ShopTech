package com.br.ShopTech.exceptionNotFound;

public class ProductNotFoundEx extends RuntimeException {
    public ProductNotFoundEx(String message) {
        super("Product Not Found");
    }
}
