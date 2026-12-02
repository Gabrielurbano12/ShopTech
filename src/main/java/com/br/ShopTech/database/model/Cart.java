package com.br.ShopTech.database.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@Table(name="cart")
public class Cart {


    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name="userId", unique = true)
    private User user;

    @Builder.Default
    private boolean ativo = true;

    //OneToOne com pedido

    //OneToMany com itemCarrinho
}
