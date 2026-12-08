package com.br.ShopTech.exceptionAlreadyExists;

public class OrderItemAlreadyExistsEx extends RuntimeException {
  public OrderItemAlreadyExistsEx(String message) {
    super(message);
  }
}
