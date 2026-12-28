package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.ICategoryRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.ItensCategoryDto;
import com.br.ShopTech.dtoRequest.ProductRequestDto;
import com.br.ShopTech.dtoResponse.ProductResponseDto;
import com.br.ShopTech.exceptionAlreadyExists.CategoryAlreadyExistsEx;
import com.br.ShopTech.exceptionAlreadyExists.ProductAlreadyExistsEx;
import com.br.ShopTech.exceptionNotFound.CategoryNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final IProductRepository productRepository;
    private final ICategoryRepository categoryRepository;

    // Metodo que cadastra produto
    @Transactional
    public ProductResponseDto createProduct(ProductRequestDto dto) throws BadRequestException, ProductAlreadyExistsEx, CategoryNotFoundEx {
        // Garante que produto seja novo
        if (productRepository.existsByProdutoAndAtivoTrue(dto.getProduto())) {
            throw new ProductAlreadyExistsEx("Product already exists");
        }

        // Valida e busca as categorias informadas no DTO
        Set<Category> categorias = resolveCategories(dto.getItensCategoria());


        // Cria novo produto
        Product product = new Product();
        product.setProduto(dto.getProduto());
        product.setDescricao(dto.getDescricao());
        product.setPreco(dto.getPreco());
        product.setCategorias(categorias);
        product.setAtivo(true);

        product = productRepository.save(product);

        return toResponse(product);
    }

    // Metodo que altera produto cadastrado (escreve no banco: NÃO pode ser readOnly)
    @Transactional
    public ProductResponseDto updateProduct(ProductRequestDto dto, Integer id) throws BadRequestException, ProductNotFoundEx, CategoryNotFoundEx, ProductAlreadyExistsEx, CategoryAlreadyExistsEx {
        // Busca produto pelo id
        Product product = findActiveProduct(id);

        // Garante que nao exista dois produtos iguais
        if (productRepository.existsByProdutoAndAtivoTrueAndIdNot(dto.getProduto(), id)) {
            throw new ProductAlreadyExistsEx("Another product with this name already exists");
        }

        // Valida e busca as categorias informadas no DTO
        Set<Category> categorias = resolveCategories(dto.getItensCategoria());

        // Altera produto
        product.setProduto(dto.getProduto());
        product.setDescricao(dto.getDescricao());
        product.setPreco(dto.getPreco());
        product.setCategorias(categorias);

        // Salva alteracoes e retorna em DTO
        return toResponse(productRepository.save(product));

    }

    // Garante fluxo na hora de atribuir uma lista de categorias ao produto.
    // Sem @Transactional: em método private o Spring ignora a anotação; ele roda
    // dentro da transação de quem o chamou (createProduct / updateProduct).
    private Set<Category> resolveCategories(List<ItensCategoryDto> itens) throws BadRequestException, CategoryNotFoundEx {

        // Garante que produto tenha ao menos uma categoria
        if (itens == null || itens.isEmpty()) {
            throw new BadRequestException("A lista de categorias não pode ser vazia");
        }

        // Produto nao deve ter categorias iguais atreladas
        Set<Integer> ids = new HashSet<>();
        for (ItensCategoryDto i : itens) {
            if (!ids.add(i.getCategoryId())) {
                throw new BadRequestException("Categoria " + i.getCategoryId() + " repetida na requisição");
            }
        }

        // Garante que categoria exista
        List<Category> encontradas = categoryRepository.findAllByIdInAndAtivoTrue(ids);
        if (encontradas.size() != ids.size()) {
            Set<Integer> achados = encontradas.stream()
                    .map(Category::getId)
                    .collect(Collectors.toSet());
            ids.removeAll(achados);
            throw new CategoryNotFoundEx("Categories not found or inactive: " + ids);
        }
        return new HashSet<>(encontradas);

    }

    // Busca um unico produto ativo pelo id (uso interno); inativo é tratado como inexistente
    private Product findActiveProduct(Integer id) {
        return productRepository.findByIdAndAtivoTrue(id)
                .orElseThrow(()->new ProductNotFoundEx("Product not found"));
    }

    // Metodo que busca produto pelo id e devolve DTO
    @Transactional(readOnly = true)
    public ProductResponseDto findById(Integer id) {
        return toResponse(findActiveProduct(id));
    }

    // Retorna todos os produtos ativos
    @Transactional(readOnly = true)
    public Page<ProductResponseDto> findAllProduct(Pageable pageable) {
        return productRepository.findAllByAtivoTrue(pageable)
                .map(this::toResponse);

    }

    // Soma unidades ao estoque
    @Transactional
    public ProductResponseDto reporEstoque(Integer id, Integer quantidade) {
        if (productRepository.reporEstoque(id, quantidade) == 0) {
            throw new ProductNotFoundEx("Product not found");
        }
        return toResponse(findActiveProduct(id));
    }

    // Metodo que inativa produto
    @Transactional
    public void inativarProduto(Integer id) {
        Product product = findActiveProduct(id);

        product.setAtivo(false);
    }

    // Expoe as informacoes dos produtos
    // Conversao centralizada no DTO
    private ProductResponseDto toResponse(Product product) {
        return ProductResponseDto.from(product);
    }
}




