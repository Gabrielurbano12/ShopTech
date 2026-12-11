package com.br.ShopTech.config;

import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.IProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sobe a aplicação inteira (profile "test", H2) e confere o FORMATO do JSON paginado,
 * que vale para todas as listas da API (produtos, categorias, carrinhos, pedidos, itens).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PageJsonFormatTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IProductRepository productRepository;

    @Test
    @DisplayName("Lista paginada: só 'content' + bloco 'page' (sem pageable, sort, first, last...)")
    void pagedResponseIsCompact() throws Exception {
        Product teclado = new Product();
        teclado.setProduto("Teclado");
        teclado.setDescricao("Teclado");
        teclado.setPreco(new BigDecimal("100.00"));
        teclado.setAtivo(true);
        productRepository.save(teclado);

        mockMvc.perform(get("/product?page=0&size=10")) // rota pública: não precisa de token
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].produto").value("Teclado"))
                .andExpect(jsonPath("$.page.size").value(10))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(1))
                // campos do formato antigo, que não devem mais aparecer
                .andExpect(jsonPath("$.pageable").doesNotExist())
                .andExpect(jsonPath("$.sort").doesNotExist())
                .andExpect(jsonPath("$.first").doesNotExist())
                .andExpect(jsonPath("$.totalElements").doesNotExist());
    }
}
