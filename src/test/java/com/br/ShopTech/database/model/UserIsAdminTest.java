package com.br.ShopTech.database.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserIsAdminTest {

    private User comPapeis(String... nomes) {
        User user = new User();
        for (String nome : nomes) {
            user.getRoles().add(Roles.builder().nome(nome).build());
        }
        return user;
    }

    @Test
    @DisplayName("Usuário com ROLE_ADMIN é administrador")
    void adminIsAdmin() {
        assertThat(comPapeis("ROLE_ADMIN").isAdmin()).isTrue();
        assertThat(comPapeis("ROLE_ALUNO", "ROLE_ADMIN").isAdmin()).isTrue();
    }

    @Test
    @DisplayName("Usuário comum ou sem papéis NÃO é administrador")
    void commonUserIsNotAdmin() {
        assertThat(comPapeis("ROLE_ALUNO").isAdmin()).isFalse();
        assertThat(comPapeis().isAdmin()).isFalse();
    }

    @Test
    @DisplayName("Segurança: nome parecido não conta (ex.: 'ADMIN' sem o prefixo ROLE_, ou minúsculas)")
    void similarNamesAreNotAdmin() {
        assertThat(comPapeis("ADMIN").isAdmin()).isFalse();
        assertThat(comPapeis("role_admin").isAdmin()).isFalse();
    }
}
