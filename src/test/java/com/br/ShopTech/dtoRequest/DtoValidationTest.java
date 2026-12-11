package com.br.ShopTech.dtoRequest;

import com.br.ShopTech.dtoResponse.AlterarItemDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testa as anotações de validação usando o mesmo motor (Hibernate Validator)
 * que o Spring executa quando encontra @Valid no controller.
 */
class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void criarValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void fecharValidator() {
        factory.close();
    }

    // Devolve o "caminho" de cada campo inválido, ex.: "password" ou "itens[0].quantidade"
    private static Set<String> camposInvalidos(Object dto) {
        return validator.validate(dto).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("RegisterRequestDto - cadastro")
    class Register {

        private RegisterRequestDto valido() {
            return new RegisterRequestDto("Fulano", "fulano@teste.com", "senhaForte123");
        }

        @Test
        @DisplayName("Cadastro válido não tem erros")
        void valid() {
            assertThat(camposInvalidos(valido())).isEmpty();
        }

        @ParameterizedTest(name = "senha com {0} caracteres")
        @ValueSource(ints = {1, 7, 73, 100})
        @DisplayName("Senha com menos de 8 ou mais de 72 caracteres é recusada")
        void passwordSize(int tamanho) {
            RegisterRequestDto dto = valido();
            dto.setPassword("a".repeat(tamanho));

            assertThat(camposInvalidos(dto)).containsExactly("password");
        }

        @ParameterizedTest(name = "senha com {0} caracteres")
        @ValueSource(ints = {8, 72})
        @DisplayName("Senha com 8 a 72 caracteres é aceita (limites)")
        void passwordSizeLimits(int tamanho) {
            RegisterRequestDto dto = valido();
            dto.setPassword("a".repeat(tamanho));

            assertThat(camposInvalidos(dto)).isEmpty();
        }

        @Test
        @DisplayName("Nome com mais de 100 caracteres é recusado")
        void nameTooLong() {
            RegisterRequestDto dto = valido();
            dto.setName("a".repeat(101));

            assertThat(camposInvalidos(dto)).containsExactly("name");
        }

        @Test
        @DisplayName("Segurança: toString() NÃO pode conter a senha")
        void toStringHidesPassword() {
            assertThat(valido().toString())
                    .contains("fulano@teste.com")
                    .doesNotContain("senhaForte123");
        }
    }

    @Nested
    @DisplayName("LoginRequestDto - login")
    class Login {

        @Test
        @DisplayName("Login NÃO exige tamanho mínimo de senha (usuários antigos continuam entrando)")
        void shortPasswordStillAllowedOnLogin() {
            assertThat(camposInvalidos(new LoginRequestDto("fulano@teste.com", "123"))).isEmpty();
        }

        @Test
        @DisplayName("Segurança: toString() NÃO pode conter a senha")
        void toStringHidesPassword() {
            assertThat(new LoginRequestDto("fulano@teste.com", "segredo123").toString())
                    .doesNotContain("segredo123");
        }
    }

    @Nested
    @DisplayName("ProductRequestDto - produto")
    class Product {

        private ProductRequestDto valido() {
            List<ItensCategoryDto> categorias = new ArrayList<>(List.of(new ItensCategoryDto(1)));
            return new ProductRequestDto("Teclado", "Teclado mecânico", new BigDecimal("199.90"), categorias);
        }

        @Test
        @DisplayName("Produto válido não tem erros")
        void valid() {
            assertThat(camposInvalidos(valido())).isEmpty();
        }

        @ParameterizedTest(name = "preço = {0}")
        @ValueSource(strings = {"0", "-1", "-0.01", "10.999"})
        @DisplayName("Preço zero, negativo ou com mais de 2 casas decimais é recusado")
        void invalidPrice(String preco) {
            ProductRequestDto dto = valido();
            dto.setPreco(new BigDecimal(preco));

            assertThat(camposInvalidos(dto)).containsExactly("preco");
        }

        @Test
        @DisplayName("Lista de categorias vazia ou ausente é recusada")
        void categoriesRequired() {
            ProductRequestDto semLista = valido();
            semLista.setItensCategoria(null);
            ProductRequestDto listaVazia = valido();
            listaVazia.setItensCategoria(List.of());

            assertThat(camposInvalidos(semLista)).containsExactly("itensCategoria");
            assertThat(camposInvalidos(listaVazia)).containsExactly("itensCategoria");
        }

        @Test
        @DisplayName("@Valid na lista: categoria com id nulo DENTRO da lista é recusada")
        void validCascadesIntoList() {
            ProductRequestDto dto = valido();
            dto.getItensCategoria().add(new ItensCategoryDto(null));

            assertThat(camposInvalidos(dto)).containsExactly("itensCategoria[1].categoryId");
        }
    }

    @Nested
    @DisplayName("Itens de carrinho e pedido")
    class Itens {

        @Test
        @DisplayName("@Valid na lista: item do carrinho com quantidade zero é recusado")
        void cartItemQuantityInsideList() {
            CartItemRequestDto dto = new CartItemRequestDto(List.of(
                    new ItemProdutoDto(10, 1),
                    new ItemProdutoDto(20, 0)));

            assertThat(camposInvalidos(dto)).containsExactly("itens[1].quantidade");
        }

        @Test
        @DisplayName("AlterarItemDto: os dois campos são opcionais")
        void alterarItemOptionalFields() {
            assertThat(camposInvalidos(new AlterarItemDto(null, null))).isEmpty();
            assertThat(camposInvalidos(new AlterarItemDto(null, 3))).isEmpty();
            assertThat(camposInvalidos(new AlterarItemDto(20, null))).isEmpty();
        }

        @Test
        @DisplayName("AlterarItemDto: se vierem, precisam ser positivos")
        void alterarItemMustBePositive() {
            assertThat(camposInvalidos(new AlterarItemDto(-1, 0)))
                    .containsExactlyInAnyOrder("productId", "quantidade");
        }

        @Test
        @DisplayName("OrderItemRequestDto: productId negativo é recusado")
        void orderItemProductIdPositive() {
            assertThat(camposInvalidos(new OrderItemRequestDto(-5, 1))).containsExactly("productId");
        }
    }
}
