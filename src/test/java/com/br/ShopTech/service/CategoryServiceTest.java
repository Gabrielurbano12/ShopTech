package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.repository.ICategoryRepository;
import com.br.ShopTech.dtoRequest.CategoryRequestDto;
import com.br.ShopTech.dtoResponse.CategoryResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;


import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private ICategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category category;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1);
        category.setCategoria("Academia");
        category.setDescricao("Atividade fisica");
        category.setAtivo(true);
    }

    private CategoryRequestDto buildDto(String categoria, String descricao) {
        CategoryRequestDto dto = new CategoryRequestDto();
        dto.setCategoria(categoria);
        dto.setDescricao(descricao);
        return dto;

    }

    @Test
    @DisplayName("Criar categoria, deve salvar categoria ativa e devolver DTO")
    void createCategory() throws CategoryAlreadyExistsEx {
        CategoryRequestDto dto = buildDto("Academia", "Atividade fisica");
        when(categoryRepository.existsByCategoriaAndAtivoTrue("Academia")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryResponseDto result = categoryService.createCategory(dto);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());

        assertTrue(captor.getValue().isAtivo());
        assertEquals("Academia", captor.getValue().getCategoria());
        assertEquals("Atividade fisica", captor.getValue().getDescricao());

        assertEquals(1,result.id());
        assertEquals("Academia", result.categoria());
        assertEquals("Atividade fisica", result.descricao());

    }
    @Test
    @DisplayName("Lancar excessao quando categoria ja existe")
    void createCategoryException()  {
        CategoryRequestDto dto = buildDto("Academia", "Atividade fisica");
        when(categoryRepository.existsByCategoriaAndAtivoTrue("Academia")).thenReturn(true);

        assertThrows(CategoryAlreadyExistsEx.class, () -> categoryService.createCategory(dto));

        verify(categoryRepository, never()).save(any());
    }


    @Test
    @DisplayName("Deve retornar todas as categorias paginadas")
    void findAllCategories() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Category> page = new PageImpl<>(List.of(category), pageable, 1);
        when(categoryRepository.findAllByAtivoTrue(pageable)).thenReturn(page);

        Page<CategoryResponseDto> result = categoryService.findAllCategories(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Academia", result.getContent().get(0).categoria());
    }

    @Test
    @DisplayName("Deve retornar DTO quando categoria existir")
    void findByCategoryId() throws Exception {
        when(categoryRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(category));

        CategoryResponseDto result = categoryService.findByCategoryId(1);

        assertEquals(1, result.id());
        assertEquals("Academia", result.categoria());
    }

    @Test
    @DisplayName("Deve lancar excessao ao buscar categoria e ela nao existir")
    void findByCategoryIdException() {
        when(categoryRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundEx.class, () -> categoryService.findByCategoryId(99));
    }

    @Test
    @DisplayName("Sucesso ao alterar categoria e retornar DTO")
    void updateCategory() throws Exception {
        CategoryRequestDto dto = buildDto("Roupas", "Vestuário em geral");
        when(categoryRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByCategoriaAndIdNotAndAtivoTrue("Roupas", 1)).thenReturn(false);

        CategoryResponseDto result = categoryService.updateCategory(1, dto);

        assertEquals("Roupas", category.getCategoria());
        assertEquals("Vestuário em geral", category.getDescricao());
        assertEquals("Roupas", result.categoria());
        assertEquals("Vestuário em geral", result.descricao());
    }

    @Test
    @DisplayName("Deve lancar excessao quando tentar alterar categoria e ela nao existir")
    void updateCategoryExceptionNotFound(){
        when(categoryRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundEx.class,
                () -> categoryService.updateCategory(99, buildDto("Roupas", "x")));

        verify(categoryRepository, never())
                .existsByCategoriaAndIdNotAndAtivoTrue(any(), any());
    }

    @Test
    @DisplayName("Deve lancar excessao quando tentar alterar categoria para outra que ja existe")
    void updateCategoryException() {
        CategoryRequestDto dto = buildDto("Roupas", "x");
        when(categoryRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByCategoriaAndIdNotAndAtivoTrue("Roupas", 1)).thenReturn(true);

        assertThrows(CategoryAlreadyExistsEx.class, () -> categoryService.updateCategory(1, dto));

        // não pode ter alterado a entidade
        assertEquals("Academia", category.getCategoria());
    }

    @Test
    @DisplayName("Sucesso ao inativar categoria")
    void inativarCategoria() throws Exception {
        when(categoryRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(category));

        categoryService.inativarCategoria(1);

        assertFalse(category.isAtivo());
    }

    @Test
    @DisplayName("Excessao ao tentar inativar categoria que nao existe")
    void inativarCategoriaException() {
        when(categoryRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundEx.class, () -> categoryService.inativarCategoria(99));
    }

}