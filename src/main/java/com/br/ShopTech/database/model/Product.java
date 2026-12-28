package com.br.ShopTech.database.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;


import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@DynamicUpdate
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String produto;

    private String descricao;

    private BigDecimal preco;

    @ManyToMany
    @JoinTable(
            name = "product_category",
            joinColumns = @JoinColumn(name="product_id"),
            inverseJoinColumns = @JoinColumn(name ="category_id")
    )
    @Builder.Default
    private Set<Category> categorias =  new HashSet<>();

    @Builder.Default
    private boolean ativo = true;

    @Builder.Default
    @Column(nullable = false)
    private Integer estoque = 0;


}
