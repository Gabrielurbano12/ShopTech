package com.br.ShopTech.exceptionNotFound;

public class CartItemNotFoundEx extends RuntimeException {
  public CartItemNotFoundEx(String message) {
    super(message);
  }
}
