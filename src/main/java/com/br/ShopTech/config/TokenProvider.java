package com.br.ShopTech.config;


import com.br.ShopTech.database.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Slf4j
@Component
public class TokenProvider {

    @Value("${jwt.expiration}")
    private long expirationTime;

    @Value("${jwt.key}")
    private String key;

    // Chave criada UMA vez, na inicialização
    private SecretKey signingKey;

    // Roda logo depois que o Spring injeta os @Value.
    // Se a JWT_KEY for curta demais (< 32 bytes para HS256), Keys.hmacShaKeyFor lança
    // WeakKeyException AQUI e a aplicação não sobe (fail-fast), em vez de cada
    // requisição falhar em silêncio depois.
    @PostConstruct
    void init() {
        this.signingKey = Keys.hmacShaKeyFor(key.getBytes());
    }

    // Gerar um token.
    // O "subject" (dono do token) é o ID do usuário, e não o e-mail: o id nunca muda nem
    // é reaproveitado. Com o e-mail, se A trocasse de e-mail e B se cadastrasse com o
    // e-mail antigo de A, o token antigo de A passaria a autenticar como B.
    public String gerarToken(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("Principal inesperado ao gerar token");
        }
        return buildToken(String.valueOf(user.getId()));
    }

    private String buildToken(String subject) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationTime);

        return Jwts.builder()
                .subject(subject)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    // Validar um token.
    // Captura SÓ os erros que significam "token ruim" (expirado, assinatura errada,
    // malformado, vazio). Qualquer outra exceção é bug e deve aparecer no log, não virar "false".
    public boolean isTokenValid(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token JWT rejeitado: {}", e.getMessage());
            return false;
        }
    }

    private Claims getClaims (String token) {
        //Validar assinatura
        //Validar expiracao
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extrair o id do usuário dono do token.
    // Lança NumberFormatException se o subject não for numérico
    // (ex.: tokens antigos, emitidos quando o subject ainda era o e-mail).
    public Integer getUserId(String token) {
        return Integer.valueOf(getClaims(token).getSubject());
    }
}
