package com.br.ShopTech.database.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    // Um usuário pode ter VÁRIOS carrinhos ao longo do tempo (os inativos ficam como
    // histórico), mas só UM ativo; essa regra é garantida no CartService
    // (existsByUserIdAndAtivoTrue em createCart e transferCart).
    // Antes era @OneToOne + unique: o carrinho inativo "ocupava a vaga" e o usuário
    // nunca mais conseguia criar outro.
    @ManyToOne
    @JoinColumn(name="userId")
    private User user;

    @Builder.Default
    private boolean ativo = true;

    @Builder.Default
    @OneToMany(mappedBy = "cart")
    @JsonIgnore
    private Set<CartItem> itens =  new HashSet<>();
}
