package com.br.ShopTech.exceptionNotFound;

public class CartNotFoundEx extends RuntimeException {
  public CartNotFoundEx(String message) {
    super(message);
  }
}
