package com.br.ShopTech.handler;

import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.TeleponeAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.*;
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
                .status(HttpStatus.CONFLICT.value())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    @ExceptionHandler(CategoryAlreadyExistsEx.class)
    public ResponseEntity<ErrorResponse> handleCategoriaAlreadyExists(CategoryAlreadyExistsEx ex) {
        ErrorResponse response = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.CONFLICT.value())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    @ExceptionHandler(CategoryNotFoundEx.class)
    public ResponseEntity<ErrorResponse> handleCategoriaNotFound(CategoryNotFoundEx ex) {
        ErrorResponse response = ErrorResponse.builder()
                .message(ex.getMessage())
                .status(HttpStatus.NOT_FOUND.value())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }
}
