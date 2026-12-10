package com.br.ShopTech.exceptionAlreadyExists;

public class OrderItemAlreadyExistsEx extends Exception {
    public OrderItemAlreadyExistsEx(String message) {
        super("Product already in order");
    }
}
