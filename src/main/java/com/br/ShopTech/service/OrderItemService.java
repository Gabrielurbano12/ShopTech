package com.br.ShopTech.service;

import com.br.ShopTech.database.repository.IOrderItemRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class OrderItemService {

    private IOrderItemRepository orderItemRepository;



}
