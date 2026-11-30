package com.br.ShopTech.handlerNotFound;

import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.EmailAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.TeleponeAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ConflictExceptionHandler {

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

}
