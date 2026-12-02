package com.br.ShopTech.exceptionAlreadyExists;

public class CartAlreadyExistsEx extends Exception{
    public CartAlreadyExistsEx(String message){
        super("Cart already exists for this user");
    }
}
