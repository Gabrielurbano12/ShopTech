package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.ICategoryRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.ItensCategoriaDto;
import com.br.ShopTech.dtoRequest.ProductRequestDto;
import com.br.ShopTech.dtoResponse.ProductResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.ProductAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import org.apache.coyote.BadRequestException;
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

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private IProductRepository productRepository;

    @Mock
    private ICategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private Category category;
    private Product product;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1);
        category.setCategoria("Academia");
        category.setDescricao("Atividade fisica");
        category.setAtivo(true);

        product = new Product();
        product.setId(1);
        product.setProduto("Halter");
        product.setDescricao("Halter de 10kg");
        product.setPreco(new BigDecimal("99.90"));
        product.setCategorias(new HashSet<>(Set.of(category)));
        product.setAtivo(true);
    }

    // Monta um item de categoria (id) para o DTO
    private ItensCategoriaDto buildItem(Integer categoryId) {
        ItensCategoriaDto item = new ItensCategoriaDto();
        item.setCategoryId(categoryId);
        return item;
    }

    // Monta o DTO de requisição com uma lista de ids de categoria
    private ProductRequestDto buildDto(String produto, String descricao, BigDecimal preco, Integer... categoryIds) {
        ProductRequestDto dto = new ProductRequestDto();
        dto.setProduto(produto);
        dto.setDescricao(descricao);
        dto.setPreco(preco);
        dto.setItensCategoria(Arrays.stream(categoryIds).map(this::buildItem).toList());
        return dto;
    }

    @Test
    @DisplayName("Criar produto: deve salvar produto ativo com as categorias e devolver DTO")
    void createProduct() throws Exception {
        ProductRequestDto dto = buildDto("Halter", "Halter de 10kg", new BigDecimal("99.90"), 1);
        when(productRepository.existsByProdutoAndAtivoTrue("Halter")).thenReturn(false);
        when(categoryRepository.findAllByIdInAndAtivoTrue(Set.of(1))).thenReturn(List.of(category));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        ProductResponseDto result = productService.createProduct(dto);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        // O que o service ENVIOU ao save (ainda sem id)
        assertTrue(captor.getValue().isAtivo());
        assertEquals("Halter", captor.getValue().getProduto());
        assertEquals("Halter de 10kg", captor.getValue().getDescricao());
        assertEquals(new BigDecimal("99.90"), captor.getValue().getPreco());
        assertEquals(Set.of(category), captor.getValue().getCategorias());

        // O que o service DEVOLVEU (id vem do mock)
        assertEquals(1, result.id());
        assertEquals("Halter", result.produto());
        assertEquals("Halter de 10kg", result.descicao());
    }

    @Test
    @DisplayName("Criar produto: deve lançar exceção quando o produto já existe")
    void createProductAlreadyExists() {
        ProductRequestDto dto = buildDto("Halter", "Qualquer", new BigDecimal("10"), 1);
        when(productRepository.existsByProdutoAndAtivoTrue("Halter")).thenReturn(true);

        assertThrows(ProductAlreadyExistsEx.class, () -> productService.createProduct(dto));

        verify(categoryRepository, never()).findAllByIdInAndAtivoTrue(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar produto: deve lançar exceção quando a lista de categorias é nula")
    void createProductNullCategories() {
        ProductRequestDto dto = buildDto("Halter", "Qualquer", new BigDecimal("10"), 1);
        dto.setItensCategoria(null);

        assertThrows(BadRequestException.class, () -> productService.createProduct(dto));

        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar produto: deve lançar exceção quando a lista de categorias é vazia")
    void createProductEmptyCategories() {
        ProductRequestDto dto = buildDto("Halter", "Qualquer", new BigDecimal("10"));

        assertThrows(BadRequestException.class, () -> productService.createProduct(dto));

        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar produto: deve lançar exceção quando a mesma categoria é repetida na requisição")
    void createProductDuplicatedCategories() {
        ProductRequestDto dto = buildDto("Halter", "Qualquer", new BigDecimal("10"), 1, 1);

        assertThrows(BadRequestException.class, () -> productService.createProduct(dto));

        verify(categoryRepository, never()).findAllByIdInAndAtivoTrue(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Criar produto: deve lançar exceção quando uma categoria não existe ou está inativa")
    void createProductCategoryNotFound() {
        ProductRequestDto dto = buildDto("Halter", "Qualquer", new BigDecimal("10"), 1, 2);

        Category categoriaExistente = new Category();
        categoriaExistente.setId(1);
        categoriaExistente.setAtivo(true);

        when(categoryRepository.findAllByIdInAndAtivoTrue(Set.of(1, 2)))
                .thenReturn(List.of(categoriaExistente));

        CategoryNotFoundEx ex = assertThrows(CategoryNotFoundEx.class,
                () -> productService.createProduct(dto));

        assertThrows(CategoryNotFoundEx.class, () -> productService.createProduct(dto));
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alterar produto: deve atualizar os campos e categorias, salvar e devolver DTO")
    void updateProduct() throws Exception {
        Category roupas = new Category();
        roupas.setId(2);
        roupas.setCategoria("Roupas");
        roupas.setAtivo(true);

        ProductRequestDto dto = buildDto("Camiseta", "Camiseta dry fit", new BigDecimal("49.90"), 2);
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));
        when(productRepository.existsByProdutoAndAtivoTrueAndIdNot("Camiseta", 1)).thenReturn(false);
        when(categoryRepository.findAllByIdInAndAtivoTrue(Set.of(2))).thenReturn(List.of(roupas));
        when(productRepository.save(product)).thenReturn(product);

        ProductResponseDto result = productService.updateProduct(dto, 1);

        // A própria entidade deve ter sido alterada
        assertEquals("Camiseta", product.getProduto());
        assertEquals("Camiseta dry fit", product.getDescricao());
        assertEquals(new BigDecimal("49.90"), product.getPreco());
        assertEquals(Set.of(roupas), product.getCategorias());

        // E o DTO devolvido reflete a mudança
        assertEquals("Camiseta", result.produto());
        assertEquals("Camiseta dry fit", result.descicao());
        verify(productRepository).save(product);
    }

    @Test
    @DisplayName("Alterar produto: deve lançar exceção quando o produto não existe")
    void updateProductNotFound() {
        when(productRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundEx.class,
                () -> productService.updateProduct(buildDto("Camiseta", "x", new BigDecimal("10"), 1), 99));

        verify(productRepository, never()).existsByProdutoAndAtivoTrueAndIdNot(any(), any());
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alterar produto: deve lançar exceção quando o nome já pertence a outro produto")
    void updateProductNameAlreadyExists() {
        ProductRequestDto dto = buildDto("Camiseta", "x", new BigDecimal("10"), 1);
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));
        when(productRepository.existsByProdutoAndAtivoTrueAndIdNot("Camiseta", 1)).thenReturn(true);

        assertThrows(ProductAlreadyExistsEx.class, () -> productService.updateProduct(dto, 1));

        // Não pode ter alterado a entidade nem salvo
        assertEquals("Halter", product.getProduto());
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alterar produto: deve lançar exceção quando uma categoria informada não existe")
    void updateProductCategoryNotFound() {
        ProductRequestDto dto = buildDto("Camiseta", "x", new BigDecimal("10"), 5);
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));
        when(productRepository.existsByProdutoAndAtivoTrueAndIdNot("Camiseta", 1)).thenReturn(false);
        when(categoryRepository.findAllByIdInAndAtivoTrue(Set.of(5))).thenReturn(List.of());

        assertThrows(CategoryNotFoundEx.class, () -> productService.updateProduct(dto, 1));

        assertEquals("Halter", product.getProduto());
        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alterar produto: deve lançar exceção quando a lista de categorias é vazia")
    void updateProductEmptyCategories() {
        ProductRequestDto dto = buildDto("Camiseta", "x", new BigDecimal("10"));
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));
        when(productRepository.existsByProdutoAndAtivoTrueAndIdNot("Camiseta", 1)).thenReturn(false);

        assertThrows(BadRequestException.class, () -> productService.updateProduct(dto, 1));

        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Buscar produto por id: deve devolver DTO quando o produto existe")
    void findById() {
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));

        ProductResponseDto result = productService.findById(1);

        assertEquals(1, result.id());
        assertEquals("Halter", result.produto());
        assertEquals("Halter de 10kg", result.descicao());
    }

    @Test
    @DisplayName("Buscar produto por id: deve lançar exceção quando o produto não existe ou está inativo")
    void findByIdNotFound() {
        when(productRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundEx.class, () -> productService.findById(99));
    }

    @Test
    @DisplayName("Listar produtos: deve devolver página de DTOs apenas com produtos ativos")
    void findAllProduct() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);
        when(productRepository.findAllByAtivoTrue(pageable)).thenReturn(page);

        Page<ProductResponseDto> result = productService.findAllProduct(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Halter", result.getContent().get(0).produto());
    }

    @Test
    @DisplayName("Inativar produto: deve marcar o produto como inativo (soft delete)")
    void inativarProduto() {
        when(productRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(product));

        productService.inativarProduto(1);

        assertFalse(product.isAtivo());
    }

    @Test
    @DisplayName("Inativar produto: deve lançar exceção quando o produto não existe ou já está inativo")
    void inativarProdutoNotFound() {
        when(productRepository.findByIdAndAtivoTrue(99)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundEx.class, () -> productService.inativarProduto(99));
    }
}