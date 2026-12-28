package com.br.ShopTech.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "jwt.key=chaveFalsaSomenteParaTestesAutomatizadosDoShopTech1234567890abcd"
})
@AutoConfigureMockMvc
@AutoConfigureTestDatabase
@DisplayName("Segurança - acesso aos endpoints")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Sem token, rota protegida retorna 401 com corpo JSON")
    void semTokenRetorna401() throws Exception {
        mockMvc.perform(get("/payments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Token ausente ou inválido"));
    }

    @Test
    @DisplayName("Usuário comum não pode aprovar pagamento e recebe 403")
    void usuarioComumNaoAprovaPagamento() throws Exception {
        mockMvc.perform(patch("/payments/1/approve")
                        .with(user("cliente@teste.com").roles("USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Usuário comum não pode repor estoque e recebe 403")
    void usuarioComumNaoRepoeEstoque() throws Exception {
        mockMvc.perform(patch("/product/1/estoque")
                        .with(user("cliente@teste.com").roles("USER"))
                        .contentType("application/json")
                        .content("{\"quantidade\": 10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Listagem de produtos é pública")
    void produtosSaoPublicos() throws Exception {
        mockMvc.perform(get("/product"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Health check é público, retorna UP e não expõe detalhes")
    void healthCheckEhPublico() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    @DisplayName("Outros endpoints do Actuator não ficam expostos")
    void outrosEndpointsDoActuatorNaoFicamExpostos() throws Exception {
        mockMvc.perform(get("/actuator/env")
                        .with(user("admin@teste.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }
}