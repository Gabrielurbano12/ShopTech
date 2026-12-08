package com.br.ShopTech.exceptionNotFound;

public class OrderItemNotFound extends RuntimeException {
  public OrderItemNotFound(String message) {
    super(message);
  }
}
