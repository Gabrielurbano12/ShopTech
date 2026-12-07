package com.br.ShopTech.exceptionNotFound;

public class OrderNotFoundEx extends Exception{
    public OrderNotFoundEx(String message) {
        super("Order not found");
    }
}
