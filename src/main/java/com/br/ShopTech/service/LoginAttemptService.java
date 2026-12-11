package com.br.ShopTech.service;

import com.br.ShopTech.exceptionTooManyRequests.TooManyLoginAttemptsEx;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protege o login contra força bruta (testar muitas senhas para o mesmo e-mail).
 *
 * Regra: depois de MAX_FAILURES senhas erradas para um e-mail, dentro de WINDOW,
 * esse e-mail fica bloqueado por WINDOW. Um login correto zera o contador.
 *
 * Limitação conhecida: os contadores ficam na memória deste servidor. Reiniciar a
 * aplicação zera tudo, e com vários servidores cada um conta separado. Para escalar,
 * trocar por Redis ou uma biblioteca como Bucket4j.
 */
@Service
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    // Acima deste tamanho, limpamos entradas vencidas, para um atacante não encher a
    // memória mandando milhões de e-mails diferentes
    private static final int CLEANUP_THRESHOLD = 10_000;

    // Estado de um e-mail. Record = classe imutável só com dados (Java 16+)
    private record Attempts(int failures, Instant firstFailure, Instant lockedUntil) {

        boolean isLocked(Instant now) {
            return lockedUntil != null && now.isBefore(lockedUntil);
        }

        boolean isExpired(Instant now) {
            Instant fim = lockedUntil != null ? lockedUntil : firstFailure.plus(WINDOW);
            return !now.isBefore(fim);
        }
    }

    // ConcurrentHashMap: várias requisições (threads) podem mexer no mapa ao mesmo tempo
    private final Map<String, Attempts> attemptsByEmail = new ConcurrentHashMap<>();

    // Relógio injetável: em produção é o relógio real; nos testes, um relógio que
    // controlamos, para "avançar 15 minutos" sem esperar de verdade
    private final Clock clock;

    @Autowired
    public LoginAttemptService() {
        this(Clock.systemUTC());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    // Chamado ANTES de conferir a senha: se bloqueado, nem tenta (nem a senha certa passa)
    public void checkNotBlocked(String email) {
        Instant now = clock.instant();
        Attempts attempts = attemptsByEmail.get(normalize(email));
        if (attempts != null && attempts.isLocked(now)) {
            long seconds = Duration.between(now, attempts.lockedUntil()).toSeconds();
            throw new TooManyLoginAttemptsEx(Math.max(seconds, 1));
        }
    }

    public void loginFailed(String email) {
        Instant now = clock.instant();
        if (attemptsByEmail.size() > CLEANUP_THRESHOLD) {
            attemptsByEmail.values().removeIf(a -> a.isExpired(now));
        }

        // compute() faz "ler + calcular + gravar" de forma atômica para a mesma chave:
        // duas falhas simultâneas não se perdem
        attemptsByEmail.compute(normalize(email), (key, atual) -> {
            if (atual == null || atual.isExpired(now)) {
                return new Attempts(1, now, null); // primeira falha (ou janela anterior venceu)
            }
            if (atual.isLocked(now)) {
                return atual; // já bloqueado: mantém o prazo original, não estende
            }
            int failures = atual.failures() + 1;
            Instant lockedUntil = failures >= MAX_FAILURES ? now.plus(WINDOW) : null;
            return new Attempts(failures, atual.firstFailure(), lockedUntil);
        });
    }

    public void loginSucceeded(String email) {
        attemptsByEmail.remove(normalize(email));
    }

    // "Fulano@X.com " e "fulano@x.com" são o mesmo e-mail: sem isso, mudar maiúsculas burlaria o limite
    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
