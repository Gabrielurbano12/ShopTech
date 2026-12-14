package com.br.ShopTech.conflictExceptionHandler;

import com.br.ShopTech.exceptionAlreadyExists.*;
import com.br.ShopTech.exceptionNotFound.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import com.br.ShopTech.exceptionTooManyRequests.TooManyLoginAttemptsEx;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * Tratamento global de exceções: transforma cada exceção em um status HTTP correto
 * e em um corpo padronizado {"message": ..., "status": ...}, sem expor detalhes internos.
 */
@Slf4j
@RestControllerAdvice
public class ConflictExceptionHandler {

    // ---------- 400 Bad Request: a requisição veio errada ----------

    @ExceptionHandler({BadRequestEx.class, org.apache.coyote.BadRequestException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        // As mensagens dessas exceções são escritas por nós, então é seguro devolvê-las
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // @Valid falhou: devolve quais campos estão inválidos (ex.: "email: E-mail invalido")
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String campos = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, campos.isEmpty() ? "Invalid request" : campos);
    }

    // JSON malformado ou tipo errado no corpo (ex.: "quantidade": "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "Malformed request body");
    }

    // Tipo errado na URL (ex.: /orders/abc quando se espera um número)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + ex.getName() + "'");
    }

    // ---------- 401 / 403: autenticação e autorização ----------

    // Mensagem única para senha errada, usuário inexistente ou inativo: não revela qual foi o motivo
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    // @PreAuthorize negou o acesso (import correto: o do Spring Security, não o de java.nio)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Access denied");
    }

    // ---------- 429 Too Many Requests ----------

    // Força bruta no login: avisa quantos segundos esperar no cabeçalho padrão Retry-After
    @ExceptionHandler(TooManyLoginAttemptsEx.class)
    public ResponseEntity<ErrorResponse> handleTooManyLoginAttempts(TooManyLoginAttemptsEx ex) {
        ResponseEntity<ErrorResponse> response = build(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        return ResponseEntity.status(response.getStatusCode())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(response.getBody());
    }

    // ---------- 404 Not Found ----------

    @ExceptionHandler({
            UserNotFoundEx.class,
            CategoryNotFoundEx.class,
            ProductNotFoundEx.class,
            CartNotFoundEx.class,
            CartItemNotFoundEx.class,
            OrderNotFoundEx.class,
            OrderItemNotFoundEx.class,
            PaymentNotFoundEx.class
    })
    public ResponseEntity<ErrorResponse> handleNotFound(Exception ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // ---------- 409 Conflict ----------

    @ExceptionHandler({
            EmailAlreadyExistsEx.class,
            CategoryAlreadyExistsEx.class,
            CartAlreadyExistsEx.class,
            ProductAlreadyExistsEx.class,
            PaymentAlreadyExistsEx.class
    })
    public ResponseEntity<ErrorResponse> handleAlreadyExists(Exception ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    // O banco recusou a gravação (ex.: coluna unique). A mensagem original tem SQL: não vai ao cliente.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade no banco: {}", ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "The operation conflicts with existing data");
    }

    // ---------- Rede de segurança: qualquer outra exceção ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        // Exceções do próprio Spring MVC (rota inexistente, método HTTP errado, etc.)
        // já sabem o status certo: respeitamos esse status em vez de transformar tudo em 500
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            return build(status, HttpStatus.valueOf(status.value()).getReasonPhrase());
        }

        // Erro inesperado de verdade: detalhes completos no log (para o desenvolvedor),
        // mensagem neutra na resposta (para o cliente)
        log.error("Erro inesperado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    // Monta o corpo padrão uma vez só, em vez de repetir o builder em cada handler
    private ResponseEntity<ErrorResponse> build(HttpStatusCode status, String message) {
        ErrorResponse body = ErrorResponse.builder()
                .message(message)
                .status(status.value())
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
