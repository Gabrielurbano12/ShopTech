package com.br.ShopTech.conflictExceptionHandler;

import com.br.ShopTech.dtoRequest.LoginRequestDto;
import com.br.ShopTech.exceptionAlreadyExists.CartAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.OrderNotFoundEx;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import com.br.ShopTech.exceptionTooManyRequests.TooManyLoginAttemptsEx;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Faz requisições HTTP simuladas contra um controller de teste que lança cada tipo de
 * exceção, e confere o status e o corpo que o ConflictExceptionHandler devolve.
 */
class ConflictExceptionHandlerTest {

    @RestController
    static class ControllerQueFalha {

        @GetMapping("/bad-request")
        void badRequest() { throw new BadRequestEx("Cart is empty"); }

        @GetMapping("/coyote-bad-request")
        void coyote() throws Exception { throw new org.apache.coyote.BadRequestException("Lista vazia"); }

        @GetMapping("/not-found")
        void notFound() throws Exception { throw new OrderNotFoundEx("Order not found"); }

        @GetMapping("/conflict")
        void conflict() throws Exception { throw new CartAlreadyExistsEx("Cart already exists for this user"); }

        @GetMapping("/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("Duplicate entry '7' for key 'cart.UK_userId' (SQL secreto)");
        }

        @GetMapping("/bad-credentials")
        void badCredentials() { throw new BadCredentialsException("Bad credentials"); }

        @GetMapping("/too-many")
        void tooMany() { throw new TooManyLoginAttemptsEx(840); }

        @GetMapping("/disabled")
        void disabled() { throw new DisabledException("User is disabled"); }

        @GetMapping("/denied")
        void denied() { throw new AuthorizationDeniedException("Access Denied"); }

        @GetMapping("/boom")
        void boom() { throw new IllegalStateException("NullPointer em com.br.ShopTech.service.Segredo linha 42"); }

        @GetMapping("/numero/{id}")
        void numero(@PathVariable Integer id) { }

        @PostMapping("/login")
        void login(@RequestBody @Valid LoginRequestDto dto) { }
    }

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ControllerQueFalha())
                .setControllerAdvice(new ConflictExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("BadRequestEx (nossa) vira 400 com a mensagem de negócio")
    void badRequestEx() throws Exception {
        mockMvc.perform(get("/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cart is empty"));
    }

    @Test
    @DisplayName("org.apache.coyote.BadRequestException (usada no ProductService) vira 400")
    void coyoteBadRequest() throws Exception {
        mockMvc.perform(get("/coyote-bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Lista vazia"));
    }

    @Test
    @DisplayName("Exceções de 'não encontrado' continuam virando 404")
    void notFound() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Order not found"));
    }

    @Test
    @DisplayName("Exceções de 'já existe' continuam virando 409")
    void alreadyExists() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cart already exists for this user"));
    }

    @Test
    @DisplayName("Segurança: violação de integridade vira 409 SEM expor o SQL")
    void dataIntegrity() throws Exception {
        mockMvc.perform(get("/integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The operation conflicts with existing data"))
                .andExpect(content().string(not(containsString("SQL"))))
                .andExpect(content().string(not(containsString("UK_userId"))));
    }

    @Test
    @DisplayName("Senha errada e usuário inativo devolvem o MESMO 401 (não revela o motivo)")
    void authenticationErrorsLookTheSame() throws Exception {
        mockMvc.perform(get("/bad-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));

        mockMvc.perform(get("/disabled"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    @DisplayName("@PreAuthorize negado vira 403 com corpo JSON")
    void accessDenied() throws Exception {
        mockMvc.perform(get("/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    @DisplayName("Segurança: erro inesperado vira 500 com mensagem neutra, sem detalhes internos")
    void unexpectedError() throws Exception {
        mockMvc.perform(get("/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(content().string(not(containsString("Segredo"))))
                .andExpect(content().string(not(containsString("com.br.ShopTech"))));
    }

    @Test
    @DisplayName("@Valid falhando vira 400 listando os campos inválidos")
    void validationError() throws Exception {
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"nao-e-email\", \"password\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("email:")))
                .andExpect(jsonPath("$.message").value(containsString("password:")));
    }

    @Test
    @DisplayName("JSON malformado vira 400 (e não 500)")
    void malformedJson() throws Exception {
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ isso não é json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    @DisplayName("Texto onde se espera número na URL vira 400 (e não 500)")
    void typeMismatch() throws Exception {
        mockMvc.perform(get("/numero/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));
    }

    @Test
    @DisplayName("Rota inexistente continua 404 e método HTTP errado continua 405 (e não 500)")
    void springMvcErrorsKeepTheirStatus() throws Exception {
        mockMvc.perform(get("/rota-que-nao-existe"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/bad-request"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("429: excesso de tentativas de login, com Retry-After dizendo quantos segundos esperar")
    void tooManyLoginAttempts() throws Exception {
        mockMvc.perform(get("/too-many"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "840"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").value("Too many login attempts. Try again later"));
    }
}
