package com.br.ShopTech.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Confere a configuração que o Spring Boot MONTA a partir do application.yaml
 * (+ application-dev.yaml quando o profile dev está ativo).
 *
 * Usa o carregador de configuração real do Spring Boot, mas com uma classe de
 * configuração vazia: nada de banco, servidor ou beans da aplicação é criado.
 */
class ConfigProfilesTest {

    @Configuration(proxyBeanMethods = false)
    static class Vazia {
    }

    private Environment carregar(String... profiles) {
        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(Vazia.class)
                .web(WebApplicationType.NONE)
                .profiles(profiles)
                // Simula as variáveis de ambiente de um servidor
                .properties("DATABASE_HOST=db.empresa.com", "DATABASE_NAME=loja")
                .run();
        Environment env = ctx.getEnvironment();
        ctx.close();
        return env;
    }

    @Test
    @DisplayName("Sem profile (produção): padrões seguros, SSL obrigatório, sem alterar tabelas e sem SQL no log")
    void defaultIsSafe() {
        Environment env = carregar();

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:mysql://db.empresa.com:3306/loja?sslMode=REQUIRED");
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(env.getProperty("spring.jpa.show-sql")).isEqualTo("false");
        assertThat(env.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
    }

    @Test
    @DisplayName("Profile dev: banco local sem SSL, ddl validate e SQL no console")
    void devProfile() {
        Environment env = carregar("dev");

        assertThat(env.getProperty("spring.datasource.url"))
                .startsWith("jdbc:mysql://localhost:3307/tech")
                .contains("useSSL=false");
        assertThat(env.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(env.getProperty("spring.jpa.show-sql")).isEqualTo("true");
    }

    @Test
    @DisplayName("Profile dev herda da base o que não sobrescreve (ex.: expiração do JWT)")
    void devInheritsFromBase() {
        assertThat(carregar("dev").getProperty("jwt.expiration")).isEqualTo("900000");
    }
}
