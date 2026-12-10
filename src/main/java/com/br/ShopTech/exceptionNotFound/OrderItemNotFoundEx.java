package com.br.ShopTech.exceptionNotFound;

public class OrderItemNotFoundEx extends Exception {
    public OrderItemNotFoundEx(String message) {
        super("Order Item Not Found");
    }
}
