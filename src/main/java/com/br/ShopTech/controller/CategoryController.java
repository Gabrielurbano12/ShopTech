package com.br.ShopTech.controller;

import com.br.ShopTech.dtoRequest.CategoryRequestDto;
import com.br.ShopTech.dtoResponse.CategoryResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import com.br.ShopTech.service.CategoryService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@Validated
@RequestMapping("/category")
public class CategoryController {

    private final CategoryService categoryService;

    // Cria categoria
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponseDto createCategory(@Valid @RequestBody CategoryRequestDto categoryRequestDto) throws CategoryAlreadyExistsEx {
       return categoryService.createCategory(categoryRequestDto);
    }

    // Busca todas categorias ativas
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<CategoryResponseDto> getAllCategories(Pageable pageable) {
        return categoryService.findAllCategories(pageable);
    }

    // Busca categoria ativa pelo id
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CategoryResponseDto getCategoryById(@PathVariable Integer id) throws CategoryNotFoundEx {
        return categoryService.findByCategoryId(id);
    }

    // Inativa categoria
    @PatchMapping("/{id}/inativar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inativarCategory(@PathVariable Integer id) throws CategoryNotFoundEx {
        categoryService.inativarCategoria(id);

    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponseDto updateCategory(@PathVariable Integer id, @RequestBody @Valid CategoryRequestDto categoryRequestDto) throws CategoryNotFoundEx, CategoryAlreadyExistsEx {
        return categoryService.updateCategory(id, categoryRequestDto);
    }
}
