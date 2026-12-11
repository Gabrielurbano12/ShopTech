package com.br.ShopTech.database.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class UserJsonTest {

    @Test
    @DisplayName("Segurança: a senha (hash) do User nunca pode ir para o JSON, mesmo serializando a entidade direto")
    void passwordMustNeverBeSerialized() {
        User user = new User();
        user.setId(1);
        user.setName("Fulano");
        user.setEmail("fulano@teste.com");
        user.setPassword("$2a$10$HASH_SECRETO");

        String json = JsonMapper.builder().build().writeValueAsString(user);

        assertThat(json)
                .contains("\"email\":\"fulano@teste.com\"")
                .doesNotContain("HASH_SECRETO")
                .doesNotContain("\"password\"");
    }
}
