package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.repository.ICategoryRepository;
import com.br.ShopTech.dtoRequest.CategoryRequestDto;
import com.br.ShopTech.dtoResponse.CategoryResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class CategoryService {

    private ICategoryRepository categoryRepository;

    @Transactional
    public CategoryResponseDto createCategory(CategoryRequestDto dto) throws CategoryAlreadyExistsEx {
        // Garante que nao exista categorias iguais
        if(categoryRepository.existsByCategoriaAndAtivoTrue(dto.getCategoria())) {
            throw new CategoryAlreadyExistsEx("Category already exists");
        }

        // Cria nova categoria
        Category category = new Category();
        category.setCategoria(dto.getCategoria());
        category.setDescricao(dto.getDescricao());
        category.setAtivo(true);

        // Salva categoria e devolve DTO
        Category savedCategory = categoryRepository.save(category);
        return new CategoryResponseDto(savedCategory.getId(),savedCategory.getCategoria(),savedCategory.getDescricao());

    }

    // Busca uma unica categoria ativa pelo id (uso interno); inativo é tratado como inexistente
    @Transactional(readOnly = true)
    private Category findActiveCategory(Integer id) throws CategoryNotFoundEx {
        return categoryRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(()->new CategoryNotFoundEx("Category Not Found"));
    }

    // Retorna todas categorias ativas
    @Transactional(readOnly = true)
    public Page<CategoryResponseDto> findAllCategories(Pageable pageable) {
        return categoryRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);
    }

    // Metodo que busca categoria pelo id e devolve DTO
    @Transactional(readOnly = true)
    public CategoryResponseDto findByCategoryId(Integer id) throws CategoryNotFoundEx {
        return toResponse(findActiveCategory(id));
    }

    // Metodo que altera a categoria e devolve
    @Transactional
    public CategoryResponseDto updateCategory(Integer id, CategoryRequestDto dto) throws CategoryNotFoundEx, CategoryAlreadyExistsEx {
        // Garante que a categoria exista
        Category category = categoryRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(()->new CategoryNotFoundEx("Category Not Found"));

        // Garante que nao seja criado duas categorias iguais
        if (categoryRepository.existsByCategoriaAndIdNotAndAtivoTrue(dto.getCategoria(),id)) {
            throw new CategoryAlreadyExistsEx("Category already exists");
        }

        // Altera categoria e descricao
        category.setCategoria(dto.getCategoria());
        category.setDescricao(dto.getDescricao());

        // Salva as mudancas de categoria
        return new CategoryResponseDto(category.getId(), category.getCategoria(),category.getDescricao());

    }

    // Inativa categoria
    @Transactional
    public void inativarCategoria(Integer id) throws CategoryNotFoundEx {
        Category category = findActiveCategory(id);

        category.setAtivo(false);
    }

    //Expõe as informacoes das categorias
    private CategoryResponseDto toResponse(Category category) {
        return new CategoryResponseDto(
                category.getId(),
                category.getCategoria(),
                category.getDescricao()
        );
    }

}
