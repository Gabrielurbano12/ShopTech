package com.br.ShopTech.controller;

import com.br.ShopTech.config.TokenProvider;
import com.br.ShopTech.database.model.Order;
import com.br.ShopTech.database.model.Payment;
import com.br.ShopTech.database.model.Roles;
import com.br.ShopTech.database.model.User;
import com.br.ShopTech.database.repository.IOrderRepository;
import com.br.ShopTech.database.repository.IPaymentRepository;
import com.br.ShopTech.database.repository.IRolesRepository;
import com.br.ShopTech.database.repository.IUserRepository;
import com.br.ShopTech.dtoRequest.PaymentRequestDto;
import com.br.ShopTech.exceptionAlreadyExists.PaymentAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.service.PaymentService;
import enums.FormaPagamentoEnum;
import enums.StatusPagamentoEnum;
import enums.StatusPedidoEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pagamentos de ponta a ponta: aplicação inteira (profile "test", H2), com token JWT de verdade
 * passando pelo filtro de segurança, controller, service e banco.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentEndpointTest {

    private static final int ID_INEXISTENTE = 999_999;
    private static final String MOTIVO = "{\"motivo\": \"Comprovante ilegível\"}";
    private static final String MENSAGEM_403 = "Você não tem permissão para acessar este recurso";

    @Autowired private MockMvc mockMvc;
    @Autowired private TokenProvider tokenProvider;
    @Autowired private PaymentService paymentService;
    @Autowired private IPaymentRepository paymentRepository;
    @Autowired private IOrderRepository orderRepository;
    @Autowired private IUserRepository userRepository;
    @Autowired private IRolesRepository rolesRepository;

    private User ana;
    private User bruno;
    private User admin;

    @BeforeEach
    void setUp() {
        ana = criarUsuario("ana", "ROLE_ALUNO");
        bruno = criarUsuario("bruno", "ROLE_ALUNO");
        admin = criarUsuario("admin", "ROLE_ADMIN");
    }

    @AfterEach
    void limparBanco() {
        paymentRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll(List.of(ana, bruno, admin));
    }

    // ---------- Apoio ----------

    private User criarUsuario(String nome, String nomeRole) {
        Roles role = rolesRepository.findByNome(nomeRole)
                .orElseGet(() -> rolesRepository.save(Roles.builder().nome(nomeRole).build()));
        return userRepository.save(User.builder()
                .name(nome).email(nome + "@pagamento.teste").password("hash").roles(Set.of(role)).build());
    }

    private Order criarPedido(User dono) {
        return orderRepository.save(Order.builder().user(dono).subtotal(new BigDecimal("150.00")).build());
    }

    private Payment criarPagamento(User dono) {
        Payment payment = new Payment();
        payment.setUser(dono);
        payment.setOrder(criarPedido(dono));
        payment.setValor(new BigDecimal("150.00"));
        payment.setFormaPagamento(FormaPagamentoEnum.PIX);
        return paymentRepository.save(payment);
    }

    private ResultActions como(User user, MockHttpServletRequestBuilder request) throws Exception {
        String token = tokenProvider.gerarToken(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private MockHttpServletRequestBuilder comCorpo(MockHttpServletRequestBuilder request, String json) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private StatusPedidoEnum statusDoPedido(Payment payment) {
        return orderRepository.findById(payment.getOrder().getId()).orElseThrow().getStatusPedido();
    }

    private StatusPagamentoEnum statusNoBanco(Payment payment) {
        return paymentRepository.findById(payment.getId()).orElseThrow().getStatus();
    }

    // ---------- Criação ----------

    @ParameterizedTest
    @EnumSource(FormaPagamentoEnum.class)
    @DisplayName("PIX, BOLETO e CARTAO são aceitos; o pagamento nasce PENDENTE com o valor do pedido")
    void acceptsEachPaymentMethod(FormaPagamentoEnum forma) throws Exception {
        Order pedido = criarPedido(ana);

        como(ana, comCorpo(post("/payments"),
                "{\"orderId\": %d, \"formaPagamento\": \"%s\"}".formatted(pedido.getId(), forma)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formaPagamento").value(forma.name()))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.valor").value(150.00))
                .andExpect(jsonPath("$.orderId").value(pedido.getId()))
                .andExpect(jsonPath("$.userId").value(ana.getId()));

        assertThat(paymentRepository.findAll()).extracting(Payment::getFormaPagamento).containsExactly(forma);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"DINHEIRO\"", "\"pix\"", "\"\"", "0", "\"0\"", "null"})
    @DisplayName("Forma de pagamento fora do enum (inclusive pela posição numérica) ou ausente: 400")
    void rejectsInvalidPaymentMethod(String valorJson) throws Exception {
        Order pedido = criarPedido(ana);

        como(ana, comCorpo(post("/payments"),
                "{\"orderId\": %d, \"formaPagamento\": %s}".formatted(pedido.getId(), valorJson)))
                .andExpect(status().isBadRequest());

        assertThat(paymentRepository.count()).isZero();
    }

    @Test
    @DisplayName("Segurança: enviar id de outro usuário e status na criação não muda dono nem PENDENTE")
    void ignoresOwnerAndStatusFromClient() throws Exception {
        Order pedido = criarPedido(ana);
        int outro = bruno.getId();

        como(ana, comCorpo(post("/payments"), """
                {"orderId": %d, "formaPagamento": "PIX", "status": "APROVADO", "valor": 0.01,
                 "userId": %d, "users_id": %d, "user": {"id": %d}, "decididoPorId": %d}
                """.formatted(pedido.getId(), outro, outro, outro, outro)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(ana.getId()))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.valor").value(150.00));

        assertThat(paymentRepository.findByUserId(Pageable.unpaged(), outro)).isEmpty();
        assertThat(paymentRepository.findAll()).extracting(Payment::getStatus)
                .containsExactly(StatusPagamentoEnum.PENDENTE);
    }

    @Test
    @DisplayName("Segurança: não dá para criar pagamento para o pedido de outra pessoa (404)")
    void cannotPayOtherUsersOrder() throws Exception {
        Order pedidoDoBruno = criarPedido(bruno);

        como(ana, comCorpo(post("/payments"),
                "{\"orderId\": %d, \"formaPagamento\": \"PIX\"}".formatted(pedidoDoBruno.getId())))
                .andExpect(status().isNotFound());

        assertThat(paymentRepository.count()).isZero();
    }

    @Test
    @DisplayName("Pedido cancelado não pode receber pagamento (400)")
    void cannotPayCanceledOrder() throws Exception {
        Order pedido = criarPedido(ana);
        pedido.cancelar();
        orderRepository.save(pedido);

        como(ana, comCorpo(post("/payments"),
                "{\"orderId\": %d, \"formaPagamento\": \"PIX\"}".formatted(pedido.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Pedido com pagamento PENDENTE não aceita outro (409); depois de RECUSADO, aceita")
    void onlyOneOpenPaymentPerOrder() throws Exception {
        Payment primeiro = criarPagamento(ana);
        String corpo = "{\"orderId\": %d, \"formaPagamento\": \"BOLETO\"}".formatted(primeiro.getOrder().getId());

        como(ana, comCorpo(post("/payments"), corpo)).andExpect(status().isConflict());
        assertThat(paymentRepository.count()).isEqualTo(1);

        como(admin, comCorpo(patch("/payments/" + primeiro.getId() + "/refuse"), MOTIVO)).andExpect(status().isOk());
        como(ana, comCorpo(post("/payments"), corpo)).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Pagamento APROVADO bloqueia um novo, mesmo que o pedido ainda esteja CRIADO (409)")
    void approvedPaymentBlocksNewOne() throws Exception {
        Payment aprovado = criarPagamento(ana);
        aprovado.aprovar(admin);
        paymentRepository.save(aprovado);

        como(ana, comCorpo(post("/payments"),
                "{\"orderId\": %d, \"formaPagamento\": \"PIX\"}".formatted(aprovado.getOrder().getId())))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Concorrência: duas criações simultâneas para o mesmo pedido gravam um só pagamento")
    void simultaneousCreationsSaveOnlyOne() throws Exception {
        for (int i = 0; i < 20; i++) {
            Order pedido = criarPedido(ana);
            long antes = paymentRepository.count();
            CyclicBarrier largada = new CyclicBarrier(2);
            Callable<Object> criar = () -> {
                largada.await();
                return paymentService.createPayment(
                        new PaymentRequestDto(pedido.getId(), FormaPagamentoEnum.PIX), ana.getId(), false);
            };

            int rejeitadas = 0;
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                for (Future<Object> resultado : executor.invokeAll(List.of(criar, criar))) {
                    try {
                        resultado.get();
                    } catch (ExecutionException e) {
                        assertThat(e.getCause()).isInstanceOf(PaymentAlreadyExistsEx.class);
                        rejeitadas++;
                    }
                }
            }

            assertThat(rejeitadas).isEqualTo(1);
            assertThat(paymentRepository.count()).isEqualTo(antes + 1);
        }
    }

    // ---------- Consulta ----------

    @Test
    @DisplayName("Listagem: usuário comum recebe só os próprios pagamentos (e o total não revela os demais)")
    void userListsOnlyOwnPayments() throws Exception {
        Payment daAna = criarPagamento(ana);
        criarPagamento(bruno);

        como(ana, get("/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(daAna.getId()))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    @DisplayName("Detalhe: o dono vê; pagamento alheio responde 404 idêntico ao de id inexistente")
    void userSeesOnlyOwnPaymentById() throws Exception {
        Payment daAna = criarPagamento(ana);
        Payment doBruno = criarPagamento(bruno);

        como(ana, get("/payments/" + daAna.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(daAna.getId()));

        String alheio = como(ana, get("/payments/" + doBruno.getId()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        String inexistente = como(ana, get("/payments/" + ID_INEXISTENTE))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertThat(alheio).isEqualTo(inexistente);
    }

    @Test
    @DisplayName("Admin vê todos os pagamentos, na listagem e pelo id")
    void adminSeesAllPayments() throws Exception {
        Payment daAna = criarPagamento(ana);
        Payment doBruno = criarPagamento(bruno);

        como(admin, get("/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", containsInAnyOrder(daAna.getId(), doBruno.getId())));
        como(admin, get("/payments/" + doBruno.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(bruno.getId()));
    }

    @Test
    @DisplayName("Sem autenticação: todas as rotas de pagamento respondem 401")
    void unauthenticatedIsBlocked() throws Exception {
        Payment payment = criarPagamento(ana);
        String rota = "/payments/" + payment.getId();

        mockMvc.perform(get("/payments")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(rota)).andExpect(status().isUnauthorized());
        mockMvc.perform(comCorpo(post("/payments"), "{}")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch(rota + "/approve")).andExpect(status().isUnauthorized());
        mockMvc.perform(comCorpo(patch(rota + "/refuse"), MOTIVO)).andExpect(status().isUnauthorized());

        assertThat(statusNoBanco(payment)).isEqualTo(StatusPagamentoEnum.PENDENTE);
    }

    // ---------- Aprovação e recusa ----------

    @Test
    @DisplayName("Admin aprova um pagamento pendente: registra quem decidiu e quando")
    void adminApproves() throws Exception {
        Payment payment = criarPagamento(ana);

        como(admin, patch("/payments/" + payment.getId() + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.decididoPorId").value(admin.getId()));

        Payment salvo = paymentRepository.findById(payment.getId()).orElseThrow();
        assertThat(salvo.getStatus()).isEqualTo(StatusPagamentoEnum.APROVADO);
        assertThat(salvo.getDecididoPor().getId()).isEqualTo(admin.getId());
        assertThat(salvo.getDataDecisao()).isNotNull();
        assertThat(salvo.getMotivoRecusa()).isNull();
    }

    @Test
    @DisplayName("Admin recusa com motivo; o dono vê o status e o motivo, mas não quem decidiu")
    void adminRefusesAndOwnerSeesReason() throws Exception {
        Payment payment = criarPagamento(ana);

        como(admin, comCorpo(patch("/payments/" + payment.getId() + "/refuse"), MOTIVO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADO"))
                .andExpect(jsonPath("$.decididoPorId").value(admin.getId()));

        assertThat(paymentRepository.findById(payment.getId()).orElseThrow().getDataDecisao()).isNotNull();
        como(ana, get("/payments/" + payment.getId()))
                .andExpect(jsonPath("$.status").value("RECUSADO"))
                .andExpect(jsonPath("$.motivoRecusa").value("Comprovante ilegível"))
                .andExpect(jsonPath("$.decididoPorId").value(nullValue()));
    }

    @Test
    @DisplayName("Aprovar marca o pedido como PAGO (e ele pode ser enviado); recusar mantém CRIADO")
    void approvalMarksOrderAsPaid() throws Exception {
        Payment aprovado = criarPagamento(ana);
        Payment recusado = criarPagamento(ana);

        como(admin, patch("/payments/" + aprovado.getId() + "/approve")).andExpect(status().isOk());
        como(admin, comCorpo(patch("/payments/" + recusado.getId() + "/refuse"), MOTIVO)).andExpect(status().isOk());

        assertThat(statusDoPedido(aprovado)).isEqualTo(StatusPedidoEnum.PAGO);
        assertThat(statusDoPedido(recusado)).isEqualTo(StatusPedidoEnum.CRIADO);
        como(admin, patch("/orders/" + aprovado.getOrder().getId() + "/ship")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Pedido cancelado: aprovar falha (400) sem gravar nada, mas o admin ainda pode recusar")
    void cannotApprovePaymentOfCanceledOrder() throws Exception {
        Payment payment = criarPagamento(ana);
        como(ana, patch("/orders/" + payment.getOrder().getId() + "/cancel")).andExpect(status().isOk());

        como(admin, patch("/payments/" + payment.getId() + "/approve")).andExpect(status().isBadRequest());
        assertThat(statusNoBanco(payment)).isEqualTo(StatusPagamentoEnum.PENDENTE);
        assertThat(statusDoPedido(payment)).isEqualTo(StatusPedidoEnum.CANCELADO);

        como(admin, comCorpo(patch("/payments/" + payment.getId() + "/refuse"), MOTIVO)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Recusar sem motivo: 400 e o pagamento continua PENDENTE")
    void refusalRequiresReason() throws Exception {
        Payment payment = criarPagamento(ana);

        como(admin, comCorpo(patch("/payments/" + payment.getId() + "/refuse"), "{\"motivo\": \" \"}"))
                .andExpect(status().isBadRequest());

        assertThat(statusNoBanco(payment)).isEqualTo(StatusPagamentoEnum.PENDENTE);
    }

    @Test
    @DisplayName("Segurança: usuário comum recebe o mesmo 403 no próprio, no alheio e em id inexistente")
    void userCannotDecide() throws Exception {
        Payment proprio = criarPagamento(ana);
        Payment alheio = criarPagamento(bruno);

        Set<String> respostas = new HashSet<>();
        for (Object id : List.of(proprio.getId(), alheio.getId(), ID_INEXISTENTE, "abc")) {
            respostas.add(como(ana, patch("/payments/" + id + "/approve"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(MENSAGEM_403))
                    .andReturn().getResponse().getContentAsString());
            respostas.add(como(ana, comCorpo(patch("/payments/" + id + "/refuse"), MOTIVO))
                    .andExpect(status().isForbidden())
                    .andReturn().getResponse().getContentAsString());
            // Nem um corpo inválido muda a resposta
            respostas.add(como(ana, comCorpo(patch("/payments/" + id + "/refuse"), "{}"))
                    .andExpect(status().isForbidden())
                    .andReturn().getResponse().getContentAsString());
        }
        // A resposta é idêntica em todos os casos: não revela se o pagamento existe nem de quem é
        assertThat(respostas).hasSize(1);

        assertThat(statusNoBanco(proprio)).isEqualTo(StatusPagamentoEnum.PENDENTE);
        assertThat(statusNoBanco(alheio)).isEqualTo(StatusPagamentoEnum.PENDENTE);
    }

    @Test
    @DisplayName("Pagamento já decidido não muda de novo (400), seja aprovado ou recusado")
    void decidedPaymentIsFinal() throws Exception {
        Payment aprovado = criarPagamento(ana);
        Payment recusado = criarPagamento(ana);
        como(admin, patch("/payments/" + aprovado.getId() + "/approve")).andExpect(status().isOk());
        como(admin, comCorpo(patch("/payments/" + recusado.getId() + "/refuse"), MOTIVO)).andExpect(status().isOk());

        for (Payment payment : List.of(aprovado, recusado)) {
            como(admin, patch("/payments/" + payment.getId() + "/approve")).andExpect(status().isBadRequest());
            como(admin, comCorpo(patch("/payments/" + payment.getId() + "/refuse"), "{\"motivo\": \"Outro\"}"))
                    .andExpect(status().isBadRequest());
        }

        assertThat(statusNoBanco(aprovado)).isEqualTo(StatusPagamentoEnum.APROVADO);
        Payment salvo = paymentRepository.findById(recusado.getId()).orElseThrow();
        assertThat(salvo.getStatus()).isEqualTo(StatusPagamentoEnum.RECUSADO);
        assertThat(salvo.getMotivoRecusa()).isEqualTo("Comprovante ilegível");
    }

    @Test
    @DisplayName("Concorrência: aprovar e recusar ao mesmo tempo -> só uma das ações vale")
    void simultaneousDecisionsApplyOnlyOnce() throws Exception {
        // Repete para dar chance real de as duas transações se cruzarem
        for (int i = 0; i < 20; i++) {
            Payment payment = criarPagamento(ana);
            CyclicBarrier largada = new CyclicBarrier(2);

            List<Callable<StatusPagamentoEnum>> acoes = List.of(
                    () -> {
                        largada.await();
                        return paymentService.approvePayment(payment.getId(), admin.getId()).status();
                    },
                    () -> {
                        largada.await();
                        return paymentService.refusePayment(payment.getId(), admin.getId(), "Motivo").status();
                    });

            StatusPagamentoEnum vencedor = null;
            int rejeitadas = 0;
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                for (Future<StatusPagamentoEnum> resultado : executor.invokeAll(acoes)) {
                    try {
                        vencedor = resultado.get();
                    } catch (ExecutionException e) {
                        assertThat(e.getCause()).isInstanceOf(BadRequestEx.class);
                        rejeitadas++;
                    }
                }
            }

            assertThat(rejeitadas).isEqualTo(1);
            assertThat(statusNoBanco(payment)).isEqualTo(vencedor);
            assertThat(statusDoPedido(payment)).isEqualTo(
                    vencedor == StatusPagamentoEnum.APROVADO ? StatusPedidoEnum.PAGO : StatusPedidoEnum.CRIADO);
        }
    }
}
