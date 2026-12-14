package com.br.ShopTech.database.model;

import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import enums.FormaPagamentoEnum;
import enums.StatusPagamentoEnum;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Dono do pagamento: definido na criação e nunca mais alterado
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "users_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPagamentoEnum formaPagamento;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    // Os campos abaixo não têm setter: só mudam por aprovar()/recusar()

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private StatusPagamentoEnum status = StatusPagamentoEnum.PENDENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decidido_por_id")
    @Setter(AccessLevel.NONE)
    private User decididoPor;

    @Setter(AccessLevel.NONE)
    private LocalDateTime dataDecisao;

    @Setter(AccessLevel.NONE)
    private String motivoRecusa;

    public void aprovar(User responsavel) {
        decidir(StatusPagamentoEnum.APROVADO, responsavel, null);
    }

    public void recusar(User responsavel, String motivo) {
        decidir(StatusPagamentoEnum.RECUSADO, responsavel, motivo);
    }

    // ÚNICO lugar do código que muda o status de um pagamento
    private void decidir(StatusPagamentoEnum novoStatus, User responsavel, String motivo) {
        if (this.status != StatusPagamentoEnum.PENDENTE) {
            throw new BadRequestEx("Only pending payments can be approved or refused");
        }
        this.status = novoStatus;
        this.decididoPor = responsavel;
        this.dataDecisao = LocalDateTime.now();
        this.motivoRecusa = motivo;
    }
}
