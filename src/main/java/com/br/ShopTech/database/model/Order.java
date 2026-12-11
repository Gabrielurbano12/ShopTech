package com.br.ShopTech.database.model;

import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.fasterxml.jackson.annotation.JsonIgnore;
import enums.StatusPedidoEnum;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "orders")
public class Order {

    //one to many com item pedido

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "users_id")
    private User user;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @JsonIgnore
    @Builder.Default
    private Set<OrderItem> Items =  new HashSet<>();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @CreationTimestamp
    @Column(nullable = false,updatable = false)
    private LocalDateTime dataCadastro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    @Builder.Default
    private StatusPedidoEnum statusPedido = StatusPedidoEnum.CRIADO;

    public void cancelar() {
        if(this.statusPedido != StatusPedidoEnum.CRIADO
        && this.statusPedido != StatusPedidoEnum.PAGO) {
            throw new BadRequestEx("Only created or paid orders can be canceled");
        }
        this.statusPedido = StatusPedidoEnum.CANCELADO;
    }

    public void pagar(){
        if(this.statusPedido != StatusPedidoEnum.CRIADO) {
            throw new BadRequestEx("Only created orders can be paid");
        }
        this.statusPedido = StatusPedidoEnum.PAGO;
    }

    public void enviar(){
        if(this.statusPedido != StatusPedidoEnum.PAGO) {
            throw new BadRequestEx("Only paid orders can be shipped");
        }
        this.statusPedido = StatusPedidoEnum.ENVIADO;
    }

    public void entregar(){
        if(this.statusPedido != StatusPedidoEnum.ENVIADO) {
            throw new BadRequestEx("Only shipped orders can be delivered");
        }
        this.statusPedido = StatusPedidoEnum.ENTREGUE;
    }
}
