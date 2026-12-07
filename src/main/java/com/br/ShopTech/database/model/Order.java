package com.br.ShopTech.database.model;

import com.br.ShopTech.exceptionNotFound.BadRequestEx;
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

    @OneToMany(mappedBy = "order",cascade = CascadeType.ALL)
    private Set<OrderItem> Items =  new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @CreationTimestamp
    @Column(nullable = false,updatable = false)
    private LocalDateTime dataCadastro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private StatusPedidoEnum statusPedido = StatusPedidoEnum.CRIADO;

    public void cancelar() {
        if(this.statusPedido != StatusPedidoEnum.CRIADO
        && this.statusPedido != StatusPedidoEnum.PAGO) {
            throw new BadRequestEx("Pedido criado ou pago pode ser cancelado");
        }
        this.statusPedido = StatusPedidoEnum.CANCELADO;
    }

    public void pagar(){
        if(this.statusPedido != StatusPedidoEnum.CRIADO) {
            throw new BadRequestEx("So pedido criado por ser pago");
        }
        this.statusPedido = StatusPedidoEnum.PAGO;
    }

    public void enviar(){
        if(this.statusPedido != StatusPedidoEnum.PAGO) {
            throw new BadRequestEx("So pedido pago por ser enviado");
        }
        this.statusPedido = StatusPedidoEnum.ENVIADO;
    }

    public void entregar(){
        if(this.statusPedido != StatusPedidoEnum.ENVIADO) {
            throw new BadRequestEx("So pedido enviado por ser entregue");
        }
        this.statusPedido = StatusPedidoEnum.ENTREGUE;
    }
}
