package com.br.ShopTech.exceptionNotFound;

public class CartItemNotFoundEx extends Exception {
    public CartItemNotFoundEx(String message) {
        super("Cart Item Not Found");
    }
}
