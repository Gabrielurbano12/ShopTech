package com.br.ShopTech.config;


import com.br.ShopTech.database.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class TokenProvider {

    @Value("${jwt.expiration}")
    private long expirationTime;

    @Value("${jwt.key}")
    private String key;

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
                .signWith(getSigninKey())
                .compact();
    }

    private SecretKey getSigninKey() {
        return Keys.hmacShaKeyFor(key.getBytes());
    }

    //Validar um token
    public boolean isTokenValid(String token) {
        try{
            getClaims(token);
            return true;
        }catch (Exception e){
            return false;
        }
    }

    private Claims getClaims (String token) {
        //Validar assinatura
        //Validar expiracao
        return Jwts.parser()
                .verifyWith(getSigninKey())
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
