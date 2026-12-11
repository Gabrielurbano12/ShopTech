package com.br.ShopTech.service;

import com.br.ShopTech.exceptionTooManyRequests.TooManyLoginAttemptsEx;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptServiceTest {

    private static final String EMAIL = "fulano@teste.com";

    /** Relógio que o teste controla: "avançar 15 minutos" sem esperar de verdade. */
    static class RelogioDeTeste extends Clock {
        private Instant agora = Instant.parse("2026-01-01T10:00:00Z");

        void avancar(Duration d) { agora = agora.plus(d); }

        @Override public Instant instant() { return agora; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    private RelogioDeTeste relogio;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        relogio = new RelogioDeTeste();
        service = new LoginAttemptService(relogio);
    }

    private void errarSenha(String email, int vezes) {
        for (int i = 0; i < vezes; i++) {
            service.loginFailed(email);
        }
    }

    @Test
    @DisplayName("4 falhas ainda permitem tentar; a 5ª bloqueia")
    void blocksOnFifthFailure() {
        errarSenha(EMAIL, 4);
        assertThatCode(() -> service.checkNotBlocked(EMAIL)).doesNotThrowAnyException();

        service.loginFailed(EMAIL);

        assertThatThrownBy(() -> service.checkNotBlocked(EMAIL))
                .isInstanceOf(TooManyLoginAttemptsEx.class)
                .extracting(e -> ((TooManyLoginAttemptsEx) e).getRetryAfterSeconds())
                .isEqualTo(15 * 60L);
    }

    @Test
    @DisplayName("O bloqueio acaba sozinho depois de 15 minutos")
    void blockExpires() {
        errarSenha(EMAIL, 5);

        relogio.avancar(Duration.ofMinutes(14));
        assertThatThrownBy(() -> service.checkNotBlocked(EMAIL)).isInstanceOf(TooManyLoginAttemptsEx.class);

        relogio.avancar(Duration.ofMinutes(1));
        assertThatCode(() -> service.checkNotBlocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Depois do bloqueio vencer, a contagem recomeça do zero (1 falha não rebloqueia)")
    void counterRestartsAfterBlockExpires() {
        errarSenha(EMAIL, 5);
        relogio.avancar(Duration.ofMinutes(15));

        service.loginFailed(EMAIL);

        assertThatCode(() -> service.checkNotBlocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Falhas espalhadas em mais de 15 minutos não se acumulam")
    void oldFailuresDoNotAccumulate() {
        errarSenha(EMAIL, 4);
        relogio.avancar(Duration.ofMinutes(16));

        errarSenha(EMAIL, 4); // nova janela: só 4 falhas nela

        assertThatCode(() -> service.checkNotBlocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Login correto zera o contador")
    void successResetsCounter() {
        errarSenha(EMAIL, 4);
        service.loginSucceeded(EMAIL);

        errarSenha(EMAIL, 4);

        assertThatCode(() -> service.checkNotBlocked(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Bloquear um e-mail não afeta outro")
    void emailsAreIndependent() {
        errarSenha(EMAIL, 5);

        assertThatCode(() -> service.checkNotBlocked("outra@teste.com")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Segurança: variar maiúsculas e espaços no e-mail não burla o limite")
    void emailIsNormalized() {
        service.loginFailed("fulano@teste.com");
        service.loginFailed("FULANO@teste.com");
        service.loginFailed(" Fulano@Teste.com ");
        service.loginFailed("fulano@TESTE.COM");
        service.loginFailed("fulano@teste.com ");

        assertThatThrownBy(() -> service.checkNotBlocked("fulano@teste.com"))
                .isInstanceOf(TooManyLoginAttemptsEx.class);
    }

    @Test
    @DisplayName("Retry-After diminui conforme o tempo passa")
    void retryAfterDecreases() {
        errarSenha(EMAIL, 5);
        relogio.avancar(Duration.ofMinutes(10));

        assertThatThrownBy(() -> service.checkNotBlocked(EMAIL))
                .extracting(e -> ((TooManyLoginAttemptsEx) e).getRetryAfterSeconds())
                .isEqualTo(5 * 60L);
    }

    @Test
    @DisplayName("Ainda bloqueado: novas falhas não estendem nem quebram o bloqueio")
    void failuresWhileLockedKeepLock() {
        errarSenha(EMAIL, 5);
        relogio.avancar(Duration.ofMinutes(5));
        service.loginFailed(EMAIL); // não deveria acontecer (login bloqueado nem confere), mas não pode quebrar

        // Continua bloqueado, e o prazo é o original: faltam 10 minutos, não 15
        assertThatThrownBy(() -> service.checkNotBlocked(EMAIL))
                .extracting(e -> ((TooManyLoginAttemptsEx) e).getRetryAfterSeconds())
                .isEqualTo(10 * 60L);
    }
}
