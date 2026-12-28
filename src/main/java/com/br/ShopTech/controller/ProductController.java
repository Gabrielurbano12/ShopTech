package com.br.ShopTech.controller;

import com.br.ShopTech.dtoRequest.ProductRequestDto;
import com.br.ShopTech.dtoResponse.ProductResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.ProductAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import com.br.ShopTech.service.ProductService;
import com.br.ShopTech.dtoRequest.ReporEstoqueDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/product")
public class ProductController {

    private final ProductService productService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponseDto createProduct(@Valid @RequestBody ProductRequestDto productRequestDto) throws BadRequestException, ProductAlreadyExistsEx, CategoryNotFoundEx {
        return productService.createProduct(productRequestDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProductResponseDto updateProduct(@RequestBody @Valid ProductRequestDto productRequestDto, @PathVariable Integer id) throws ProductNotFoundEx, CategoryNotFoundEx, BadRequestException, CategoryAlreadyExistsEx, ProductAlreadyExistsEx {
        return productService.updateProduct(productRequestDto, id);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<ProductResponseDto> getAllProducts(Pageable pageable) {
        return productService.findAllProduct(pageable);
    }

    @GetMapping("{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProductResponseDto getProductById(@PathVariable Integer id) {
        return productService.findById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/estoque")
    @ResponseStatus(HttpStatus.OK)
    public ProductResponseDto reporEstoque(@PathVariable Integer id, @Valid @RequestBody ReporEstoqueDto dto) {
        return productService.reporEstoque(id, dto.quantidade());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("{id}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativarProduct(@PathVariable Integer id) {
        productService.inativarProduto(id);
    }
}
