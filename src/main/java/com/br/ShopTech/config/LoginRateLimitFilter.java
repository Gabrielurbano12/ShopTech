package com.br.ShopTech.config;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/v1/auth/login";
    private static final int MAX_TENTATIVAS = 5;
    private static final Duration JANELA =  Duration.ofMinutes(1);

    // um balde de tentativas para cada IP
    private final Map<String, Bucket> buckets =  new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request){
        // so aplica no POST de login
        return !("POST".equalsIgnoreCase(request.getMethod())
                && LOGIN_PATH.equals(request.getServletPath()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        Bucket bucket = buckets.computeIfAbsent(ip, k -> novoBucket());

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        log.info("IP={} consumiu={} restantes={} esperaMs={}",
                ip, probe.isConsumed(), probe.getRemainingTokens(),
                TimeUnit.NANOSECONDS.toMillis(probe.getNanosToWaitForRefill()));

        if(probe.isConsumed()){
            chain.doFilter(request,response);
            return;
        }
        long segundos = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
        log.warn("Rate limit de login atingido para o IP {}", ip);

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());   // 429
        response.setHeader("Retry-After", String.valueOf(segundos));
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
            {"title":"Muitas tentativas","status":429,"detail":"Tente novamente em %d segundos"}
            """.formatted(segundos));
    }

    private Bucket novoBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(MAX_TENTATIVAS)
                        .refillGreedy(MAX_TENTATIVAS, JANELA))
                .build();
    }

}
