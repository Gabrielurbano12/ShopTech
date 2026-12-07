package com.br.ShopTech.database.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;


@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@Table(name="cart_item",uniqueConstraints = @UniqueConstraint(columnNames = {"cart_id","product_id"}))
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name="cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(optional = false)
    @JoinColumn(name="product_id", nullable = false)
    private Product product;

    @JoinColumn(nullable = false)
    private Integer quantidade;

    @JoinColumn(nullable = false)
    private BigDecimal precoUnitario;

    @JoinColumn(nullable = false)
    private BigDecimal subtotal;

}
