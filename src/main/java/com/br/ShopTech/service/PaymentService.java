package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Order;
import com.br.ShopTech.database.model.Payment;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IPaymentRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.PaymentRequestDto;
import com.br.ShopTech.dtoResponse.PaymentResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.PaymentAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import com.br.ShopTech.exceptionNotFound.PaymentNotFoundEx;
import enums.StatusPagamentoEnum;
import enums.StatusPedidoEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final IPaymentRepository paymentRepository;
    private final IOrderRepository orderRepository;
    private final IUserRepository userRepository;

    // O dono é sempre o usuário autenticado, e só dá para pagar o PRÓPRIO pedido (vale também para admin)
    @Transactional
    public PaymentResponseDto createPayment(PaymentRequestDto dto, Integer userId, boolean isAdmin)
            throws OrderNotFoundEx, PaymentAlreadyExistsEx {
        Order order = orderRepository.findByIdAndUserIdForUpdate(dto.getOrderId(), userId)
                .orElseThrow(() -> new OrderNotFoundEx("Order not found"));

        if (order.getStatusPedido() != StatusPedidoEnum.CRIADO) {
            throw new BadRequestEx("Only created orders can be paid");
        }

        // Um pagamento em aberto (ou aprovado) por pedido; se foi RECUSADO, o cliente pode tentar de novo
        if (paymentRepository.existsByOrderIdAndStatusIn(order.getId(),
                List.of(StatusPagamentoEnum.PENDENTE, StatusPagamentoEnum.APROVADO))) {
            throw new PaymentAlreadyExistsEx("Order already has a pending or approved payment");
        }

        Payment payment = new Payment();
        payment.setUser(order.getUser());
        payment.setOrder(order);
        payment.setValor(order.getSubtotal());
        payment.setFormaPagamento(dto.getFormaPagamento());

        return toResponse(paymentRepository.save(payment), isAdmin);
    }

    // Admin vê todos; para o usuário comum, o filtro por dono é feito na própria consulta ao banco
    @Transactional(readOnly = true)
    public Page<PaymentResponseDto> getPayments(Pageable pageable, Integer userId, boolean isAdmin) {
        Page<Payment> payments = isAdmin
                ? paymentRepository.findAll(pageable)
                : paymentRepository.findByUserId(pageable, userId);
        return payments.map(payment -> toResponse(payment, isAdmin));
    }

    // Pagamento alheio ou inexistente -> mesmo 404 (não revela se o pagamento de outra pessoa existe)
    @Transactional(readOnly = true)
    public PaymentResponseDto getPaymentById(Integer id, Integer userId, boolean isAdmin) throws PaymentNotFoundEx {
        Payment payment = (isAdmin
                ? paymentRepository.findById(id)
                : paymentRepository.findByIdAndUserId(id, userId))
                .orElseThrow(() -> new PaymentNotFoundEx("Payment not found"));
        return toResponse(payment, isAdmin);
    }

    // approvePayment e refusePayment são a porta de entrada para mudar o status
    // (hoje chamada pelo admin; no futuro, um gateway pode usar os mesmos métodos).
    // Quem PODE chamar é decidido antes, na rota.
    //
    // Aprovar também marca o pedido como PAGO, na mesma transação: se o pedido não puder ser pago
    // (ex.: foi cancelado), nada é gravado e o pagamento continua PENDENTE.
    @Transactional
    public PaymentResponseDto approvePayment(Integer id, Integer adminId) throws PaymentNotFoundEx, OrderNotFoundEx {
        Payment payment = findPaymentForUpdate(id);

        Order order = orderRepository.findByIdForUpdate(payment.getOrder().getId())
                .orElseThrow(() -> new OrderNotFoundEx("Order not found"));

        payment.aprovar(userRepository.getReferenceById(adminId));
        order.pagar();

        return toResponse(payment, true);
    }

    @Transactional
    public PaymentResponseDto refusePayment(Integer id, Integer adminId, String motivo) throws PaymentNotFoundEx {
        Payment payment = findPaymentForUpdate(id);

        payment.recusar(userRepository.getReferenceById(adminId), motivo);

        return toResponse(payment, true);
    }

    private Payment findPaymentForUpdate(Integer id) throws PaymentNotFoundEx {
        return paymentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new PaymentNotFoundEx("Payment not found"));
    }

    private PaymentResponseDto toResponse(Payment payment, boolean isAdmin) {
        return new PaymentResponseDto(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getUser().getId(),
                payment.getValor(),
                payment.getFormaPagamento(),
                payment.getStatus(),
                payment.getMotivoRecusa(),
                isAdmin && payment.getDecididoPor() != null ? payment.getDecididoPor().getId() : null,
                payment.getDataDecisao(),
                payment.getDataCadastro()
        );
    }

}
