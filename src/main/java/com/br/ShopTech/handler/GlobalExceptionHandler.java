package com.br.ShopTech.handler;

import com.br.ShopTech.exception.EmailAlreadyExistsEx;
import com.br.ShopTech.exception.ErrorResponse;
import com.br.ShopTech.exception.TeleponeAlreadyExistsEx;
import com.br.ShopTech.exception.UserNotFoundEx;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundEx.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundEx ex) {
       ErrorResponse response = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.NOT_FOUND.value())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
    @ExceptionHandler(EmailAlreadyExistsEx.class)
    public ResponseEntity<ErrorResponse> handleEmailAlreayExists(EmailAlreadyExistsEx ex) {
        ErrorResponse response = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.CONFLICT.value())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    @ExceptionHandler(TeleponeAlreadyExistsEx.class)
    public ResponseEntity<ErrorResponse> handleTelefoneAlreadyExists(TeleponeAlreadyExistsEx ex) {
        ErrorResponse response = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.NOT_FOUND.value())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
