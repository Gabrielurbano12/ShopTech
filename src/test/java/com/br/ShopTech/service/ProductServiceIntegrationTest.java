package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Category;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.ICategoryRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.ItensCategoryDto;
import com.br.ShopTech.dtoRequest.ProductRequestDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@Import(ProductService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("ProductService - integração com o banco")
class ProductServiceIntegrationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private IProductRepository productRepository;

    @Autowired
    private ICategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // Sem transação externa não há rollback automático: limpamos o banco à mão
    @AfterEach
    void limparBanco() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    private Category salvarCategoria(String nome) {
        Category category = new Category();
        category.setCategoria(nome);
        category.setDescricao("Descrição de " + nome);
        category.setAtivo(true);
        return categoryRepository.save(category);
    }

    private Product salvarProduto(Category category) {
        Product product = new Product();
        product.setProduto("Teclado");
        product.setDescricao("Teclado simples");
        product.setPreco(new BigDecimal("100.00"));
        product.setCategorias(Set.of(category));
        product.setAtivo(true);
        return productRepository.save(product);
    }

    @Test
    @DisplayName("Deve GRAVAR no banco as alterações do produto (nome, descrição, preço e categorias)")
    void shouldPersistProductUpdate() throws Exception {
        Category perifericos = salvarCategoria("Periféricos");
        Category gamer = salvarCategoria("Gamer");
        Product product = salvarProduto(perifericos);

        ProductRequestDto dto = new ProductRequestDto(
                "Teclado Mecânico",
                "Teclado mecânico RGB",
                new BigDecimal("349.90"),
                List.of(new ItensCategoryDto(gamer.getId())));

        productService.updateProduct(dto, product.getId());


        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Product doBanco = productRepository.findById(product.getId()).orElseThrow();
            assertThat(doBanco.getProduto()).isEqualTo("Teclado Mecânico");
            assertThat(doBanco.getDescricao()).isEqualTo("Teclado mecânico RGB");
            assertThat(doBanco.getPreco()).isEqualByComparingTo("349.90");
            assertThat(doBanco.getCategorias())
                    .extracting(Category::getCategoria)
                    .containsExactly("Gamer");
        });
    }

    @Test
    @DisplayName("Resposta do produto vira JSON mesmo DEPOIS da transação fechar (sem depender do open-in-view)")
    void productResponseSerializesOutsideTransaction() throws Exception {
        Category perifericos = salvarCategoria("Periféricos");
        Product product = salvarProduto(perifericos);

        // O service abre e FECHA a transação; o DTO volta "solto", como chega ao controller
        Object resposta = productService.findById(product.getId());

        // É isto que o Spring MVC faz depois do controller: transformar a resposta em JSON
        String json = JsonMapper.builder().build().writeValueAsString(resposta);

        assertThat(json).contains("\"categoria\":\"Periféricos\"");
        assertThat(json).contains("\"descricao\":\"Teclado simples\"");
        assertThat(json).doesNotContain("descicao");

    }
    @Test
    @DisplayName("Repor soma ao estoque atual, em vez de substituir")
    void shouldAddToStock() {
        Product product = salvarProduto(salvarCategoria("Periféricos"));

        productService.reporEstoque(product.getId(), 10);
        var resposta = productService.reporEstoque(product.getId(), 5);

        assertThat(resposta.estoque()).isEqualTo(15);
    }

    @Test
    @DisplayName("Editar o preço não apaga uma mudança de estoque feita ao mesmo tempo")
    void priceUpdateMustNotOverwriteStock() {
        Product product = salvarProduto(salvarCategoria("Periféricos"));
        TransactionTemplate edicao = new TransactionTemplate(transactionManager);
        TransactionTemplate outraPessoa = new TransactionTemplate(transactionManager);
        outraPessoa.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);

        edicao.executeWithoutResult(status -> {
            Product lido = productRepository.findById(product.getId()).orElseThrow(); // leu estoque 0
            outraPessoa.executeWithoutResult(s -> productRepository.reporEstoque(product.getId(), 10));
            lido.setPreco(new BigDecimal("80.00"));
        });

        assertThat(productService.findById(product.getId()).estoque()).isEqualTo(10);
    }
}
