package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoRequest.ItemProdutoDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartItemServiceTest {

    // Dono do carrinho 1 e um "outro" usuário, para testar acesso indevido
    private static final int DONO_ID = 5;
    private static final int OUTRO_USUARIO_ID = 6;
    private static final boolean ADMIN = true;
    private static final boolean NAO_ADMIN = false;

    @Mock
    private ICartItemRepository cartItemRepository;

    @Mock
    private ICartRepository cartRepository;

    @Mock
    private IProductRepository productRepository;

    @InjectMocks
    private CartItemService cartItemService;

    private Cart buildCart(Integer id) {
        Cart cart = new Cart();
        cart.setId(id);
        return cart;
    }

    private Product buildProduct(Integer id, String preco) {
        Product product = new Product();
        product.setId(id);
        product.setPreco(new BigDecimal(preco));
        return product;
    }

    private CartItem buildCartItem(Integer id, Cart cart, Product product, Integer quantidade) {
        CartItem item = new CartItem();
        item.setId(id);
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(product.getPreco());
        item.setSubtotal(product.getPreco().multiply(BigDecimal.valueOf(quantidade)));
        return item;
    }

    private ItemProdutoDto buildItemDto(Integer productId, Integer quantidade) {
        ItemProdutoDto dto = new ItemProdutoDto();
        dto.setProductId(productId);
        dto.setQuantidade(quantidade);
        return dto;
    }

    private CartItemRequestDto buildRequest(ItemProdutoDto... itens) {
        CartItemRequestDto dto = new CartItemRequestDto();
        dto.setItens(new ArrayList<>(List.of(itens)));
        return dto;
    }

    // Simula "o carrinho 1 existe, está ativo e pertence ao DONO_ID"
    private Cart stubCarrinhoDoDono() {
        Cart cart = buildCart(1);
        when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, DONO_ID)).thenReturn(Optional.of(cart));
        return cart;
    }

    @Nested
    @DisplayName("createItemCart - criar itens no carrinho")
    class CreateItemCart {

        @Test
        @DisplayName("Deve criar um item no carrinho calculando preço unitário e subtotal")
        void shouldCreteItemSucccesfuly() throws Exception {
            stubCarrinhoDoDono();
            Product product = buildProduct(10, "25.00");

            when(productRepository.findByIdAndAtivoTrue(10)).thenReturn(Optional.of(product));
            when(cartItemRepository.findByCartIdAndProductId(1, 10)).thenReturn(Optional.empty());
            when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> {
                CartItem saved = inv.getArgument(0);
                saved.setId(100);
                return saved;
            });

            List<CartItemResponseDto> result =
                    cartItemService.createItemCart(1, buildRequest(buildItemDto(10, 2)), DONO_ID);

            assertThat(result).hasSize(1);
            CartItemResponseDto response = result.get(0);
            assertThat(response.id()).isEqualTo(100);
            assertThat(response.cartId()).isEqualTo(1);
            assertThat(response.productId()).isEqualTo(10);
            assertThat(response.quantidade()).isEqualTo(2);
            assertThat(response.precoUnitario()).isEqualByComparingTo("25.00");
            assertThat(response.subtotal()).isEqualByComparingTo("50.00");
        }

        @Test
        @DisplayName("Deve salvar o item com os dados corretos (carrinho, produto, quantidade, preço e subtotal)")
        void shouldSaveItemWithCorrectData() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            Product product = buildProduct(10, "12.50");

            when(productRepository.findByIdAndAtivoTrue(10)).thenReturn(Optional.of(product));
            when(cartItemRepository.findByCartIdAndProductId(1, 10)).thenReturn(Optional.empty());
            when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));

            cartItemService.createItemCart(1, buildRequest(buildItemDto(10, 4)), DONO_ID);

            ArgumentCaptor<CartItem> captor = ArgumentCaptor.forClass(CartItem.class);
            verify(cartItemRepository).save(captor.capture());
            CartItem saved = captor.getValue();

            assertThat(saved.getCart()).isSameAs(cart);
            assertThat(saved.getProduct()).isSameAs(product);
            assertThat(saved.getQuantidade()).isEqualTo(4);
            assertThat(saved.getPrecoUnitario()).isEqualByComparingTo("12.50");
            assertThat(saved.getSubtotal()).isEqualByComparingTo("50.00");
        }

        @Test
        @DisplayName("Deve criar vários itens de uma vez quando a lista tem produtos diferentes")
        void shouldCreateMultipleItems() throws Exception {
            stubCarrinhoDoDono();
            Product p1 = buildProduct(10, "10.00");
            Product p2 = buildProduct(20, "5.00");

            when(productRepository.findByIdAndAtivoTrue(10)).thenReturn(Optional.of(p1));
            when(productRepository.findByIdAndAtivoTrue(20)).thenReturn(Optional.of(p2));
            when(cartItemRepository.findByCartIdAndProductId(1, 10)).thenReturn(Optional.empty());
            when(cartItemRepository.findByCartIdAndProductId(1, 20)).thenReturn(Optional.empty());
            when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));

            List<CartItemResponseDto> result = cartItemService.createItemCart(
                    1, buildRequest(buildItemDto(10, 1), buildItemDto(20, 3)), DONO_ID);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).subtotal()).isEqualByComparingTo("10.00");
            assertThat(result.get(1).subtotal()).isEqualByComparingTo("15.00");
            verify(cartItemRepository, times(2)).save(any(CartItem.class));
        }

        @Test
        @DisplayName("Deve lançar CartNotFoundEx quando o carrinho não existe ou está inativo")
        void shouldThrowWhenCartNotFound() {
            when(cartRepository.findByIdAndUserIdAndAtivoTrue(99, DONO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.createItemCart(99, buildRequest(buildItemDto(10, 1)), DONO_ID))
                    .isInstanceOf(CartNotFoundEx.class)
                    .hasMessage("Cart not found");

            verifyNoInteractions(productRepository);
            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Segurança: NÃO deve adicionar item no carrinho de outro usuário")
        void shouldNotAddItemToOtherUsersCart() {
            // O carrinho 1 é do DONO; para o OUTRO usuário a busca filtrada por dono não acha nada
            when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(buildItemDto(10, 1)), OUTRO_USUARIO_ID))
                    .isInstanceOf(CartNotFoundEx.class);

            // Nem o admin-path (busca sem dono) pode ser usado aqui
            verify(cartRepository, never()).findByIdAndAtivoTrue(anyInt());
            verifyNoInteractions(productRepository);
            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BadRequestEx quando a lista de itens está vazia")
        void shouldThrowWhenItemListIsEmpty() {
            stubCarrinhoDoDono();

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(), DONO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("The item list is empty");

            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BadRequestEx quando o id do produto vem nulo")
        void shouldThrowWhenProductIdIsNull() {
            stubCarrinhoDoDono();

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(buildItemDto(null, 1)), DONO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Product id is required");

            verifyNoInteractions(productRepository);
            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BadRequestEx quando o mesmo produto se repete na requisição")
        void shouldThrowWhenProductIsRepeatedInRequest() {
            stubCarrinhoDoDono();

            assertThatThrownBy(() -> cartItemService.createItemCart(
                    1, buildRequest(buildItemDto(10, 1), buildItemDto(10, 2)), DONO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Product 10 is repeated in the request");

            verifyNoInteractions(productRepository);
            verify(cartItemRepository, never()).save(any());
        }

        @ParameterizedTest(name = "quantidade = {0}")
        @NullSource
        @ValueSource(ints = {0, -1, -10})
        @DisplayName("Deve lançar BadRequestEx quando a quantidade é nula, zero ou negativa")
        void shouldThrowWhenQuantityIsInvalid(Integer quantidade) {
            stubCarrinhoDoDono();

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(buildItemDto(10, quantidade)), DONO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Quantity must be greater than zero");

            verifyNoInteractions(productRepository);
            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Não deve salvar nenhum item quando um dos itens da lista é inválido")
        void shouldNotSaveAnyItemWhenOneIsInvalid() {
            stubCarrinhoDoDono();

            assertThatThrownBy(() -> cartItemService.createItemCart(
                    1, buildRequest(buildItemDto(10, 1), buildItemDto(20, 0)), DONO_ID))
                    .isInstanceOf(BadRequestEx.class);

            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar ProductNotFoundEx quando o produto não existe ou está inativo")
        void shouldThrowWhenProductNotFound() {
            stubCarrinhoDoDono();
            when(productRepository.findByIdAndAtivoTrue(10)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(buildItemDto(10, 1)), DONO_ID))
                    .isInstanceOf(ProductNotFoundEx.class)
                    .hasMessage("Product not found");

            verify(cartItemRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BadRequestEx quando o produto já está no carrinho")
        void shouldThrowWhenProductAlreadyInCart() {
            Cart cart = stubCarrinhoDoDono();
            Product product = buildProduct(10, "25.00");
            CartItem existente = buildCartItem(50, cart, product, 1);

            when(productRepository.findByIdAndAtivoTrue(10)).thenReturn(Optional.of(product));
            when(cartItemRepository.findByCartIdAndProductId(1, 10)).thenReturn(Optional.of(existente));

            assertThatThrownBy(() -> cartItemService.createItemCart(1, buildRequest(buildItemDto(10, 2)), DONO_ID))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("This product is already in the cart");

            verify(cartItemRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateItem - alterar item do carrinho")
    class UpdateItem {

        @Test
        @DisplayName("Deve alterar somente a quantidade e recalcular o subtotal")
        void shouldUpdateOnlyQuantity() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            CartItem item = buildCartItem(100, cart, buildProduct(10, "20.00"), 2);
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            CartItemResponseDto response =
                    cartItemService.updateItem(100, 1, new AlterarItemDto(null, 5), DONO_ID, NAO_ADMIN);

            assertThat(response.productId()).isEqualTo(10);
            assertThat(response.quantidade()).isEqualTo(5);
            assertThat(response.precoUnitario()).isEqualByComparingTo("20.00");
            assertThat(response.subtotal()).isEqualByComparingTo("100.00");
            verifyNoInteractions(productRepository);
        }

        @Test
        @DisplayName("Deve trocar o produto e atualizar preço unitário e subtotal com o preço do novo produto")
        void shouldUpdateProduct() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            CartItem item = buildCartItem(100, cart, buildProduct(10, "20.00"), 2);
            Product novo = buildProduct(20, "40.00");

            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));
            when(productRepository.findByIdAndAtivoTrue(20)).thenReturn(Optional.of(novo));
            when(cartItemRepository.existsByCartIdAndProductId(1, 20)).thenReturn(false);

            CartItemResponseDto response =
                    cartItemService.updateItem(100, 1, new AlterarItemDto(20, null), DONO_ID, NAO_ADMIN);

            assertThat(response.productId()).isEqualTo(20);
            assertThat(response.quantidade()).isEqualTo(2);
            assertThat(response.precoUnitario()).isEqualByComparingTo("40.00");
            assertThat(response.subtotal()).isEqualByComparingTo("80.00");
        }

        @Test
        @DisplayName("Deve recalcular o preço unitário com o preço atual do produto")
        void shouldRecalculateWithCurrentProductPrice() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            Product product = buildProduct(10, "20.00");
            CartItem item = buildCartItem(100, cart, product, 2);
            // o produto ficou mais caro depois que o item foi criado
            product.setPreco(new BigDecimal("30.00"));
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            CartItemResponseDto response =
                    cartItemService.updateItem(100, 1, new AlterarItemDto(null, 3), DONO_ID, NAO_ADMIN);

            assertThat(response.precoUnitario()).isEqualByComparingTo("30.00");
            assertThat(response.subtotal()).isEqualByComparingTo("90.00");
        }

        @Test
        @DisplayName("Segurança: NÃO deve alterar item do carrinho de outro usuário")
        void shouldNotUpdateOtherUsersItem() {
            when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.updateItem(100, 1, new AlterarItemDto(null, 5), OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(CartNotFoundEx.class);

            verify(cartItemRepository, never()).findByIdAndCartId(any(), any());
        }

        @Test
        @DisplayName("Deve lançar CartItemNotFoundEx quando o item não existe no carrinho")
        void shouldThrowWhenItemNotFound() {
            stubCarrinhoDoDono();
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.updateItem(100, 1, new AlterarItemDto(null, 2), DONO_ID, NAO_ADMIN))
                    .isInstanceOf(CartItemNotFoundEx.class)
                    .hasMessage("Cart item not found");

            verifyNoInteractions(productRepository);
        }

        @ParameterizedTest(name = "quantidade = {0}")
        @ValueSource(ints = {0, -1, -10})
        @DisplayName("Deve lançar BadRequestEx quando a nova quantidade é zero ou negativa")
        void shouldThrowWhenNewQuantityIsInvalid(Integer quantidade) {
            Cart cart = stubCarrinhoDoDono();
            CartItem item = buildCartItem(100, cart, buildProduct(10, "20.00"), 2);
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            assertThatThrownBy(() -> cartItemService.updateItem(100, 1, new AlterarItemDto(null, quantidade), DONO_ID, NAO_ADMIN))
                    .isInstanceOf(BadRequestEx.class)
                    .hasMessage("Quantity must be greater than zero");

            // a quantidade original não pode ter sido alterada
            assertThat(item.getQuantidade()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("getAllCartItens - listar itens do carrinho paginados")
    class GetAllCartItens {

        @Test
        @DisplayName("Deve retornar a página de itens do carrinho convertidos para DTO")
        void shouldReturnPageOfItems() {
            Cart cart = buildCart(1);
            CartItem i1 = buildCartItem(1, cart, buildProduct(10, "10.00"), 1);
            CartItem i2 = buildCartItem(2, cart, buildProduct(20, "5.00"), 2);
            Pageable pageable = PageRequest.of(0, 10);

            when(cartItemRepository.findByCartId(pageable, 1))
                    .thenReturn(new PageImpl<>(List.of(i1, i2), pageable, 2));

            Page<CartItemResponseDto> result = cartItemService.getAllCartItens(1, pageable);

            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).extracting(CartItemResponseDto::productId)
                    .containsExactly(10, 20);
            assertThat(result.getContent()).extracting(CartItemResponseDto::subtotal)
                    .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                    .containsExactly(new BigDecimal("10.00"), new BigDecimal("10.00"));
        }

        @Test
        @DisplayName("Deve retornar página vazia quando o carrinho não tem itens")
        void shouldReturnEmptyPage() {
            Pageable pageable = PageRequest.of(0, 10);

            when(cartItemRepository.findByCartId(pageable, 1))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            Page<CartItemResponseDto> result = cartItemService.getAllCartItens(1, pageable);

            assertThat(result.getContent()).isEmpty();
            assertThat(result.getTotalElements()).isZero();
        }
    }

    @Nested
    @DisplayName("getCartItemById - buscar item do carrinho pelo id")
    class GetCartItemById {

        @Test
        @DisplayName("Deve retornar o item quando ele existe no carrinho do usuário")
        void shouldReturnItem() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            CartItem item = buildCartItem(100, cart, buildProduct(10, "15.00"), 3);
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            CartItemResponseDto response = cartItemService.getCartItemById(100, 1, DONO_ID, NAO_ADMIN);

            assertThat(response.id()).isEqualTo(100);
            assertThat(response.cartId()).isEqualTo(1);
            assertThat(response.productId()).isEqualTo(10);
            assertThat(response.quantidade()).isEqualTo(3);
            assertThat(response.subtotal()).isEqualByComparingTo("45.00");
        }

        @Test
        @DisplayName("Admin consegue ver item de carrinho de qualquer usuário")
        void adminShouldReturnItem() throws Exception {
            Cart cart = buildCart(1);
            CartItem item = buildCartItem(100, cart, buildProduct(10, "15.00"), 3);
            when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            CartItemResponseDto response = cartItemService.getCartItemById(100, 1, OUTRO_USUARIO_ID, ADMIN);

            assertThat(response.id()).isEqualTo(100);
        }

        @Test
        @DisplayName("Segurança: NÃO deve devolver item do carrinho de outro usuário")
        void shouldNotReturnOtherUsersItem() {
            when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.getCartItemById(100, 1, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(CartNotFoundEx.class);

            verify(cartItemRepository, never()).findByIdAndCartId(any(), any());
        }

        @Test
        @DisplayName("Deve lançar CartItemNotFoundEx quando o item não existe no carrinho")
        void shouldThrowWhenItemNotFound() {
            stubCarrinhoDoDono();
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.getCartItemById(100, 1, DONO_ID, NAO_ADMIN))
                    .isInstanceOf(CartItemNotFoundEx.class)
                    .hasMessage("Cart item not found");
        }
    }

    @Nested
    @DisplayName("deleteCartItem - deletar item do carrinho")
    class DeleteCartItem {

        @Test
        @DisplayName("Deve deletar o item quando ele existe e o carrinho é do usuário")
        void shouldDeleteItem() throws Exception {
            Cart cart = stubCarrinhoDoDono();
            CartItem item = buildCartItem(100, cart, buildProduct(10, "15.00"), 3);
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.of(item));

            cartItemService.deleteCartItem(100, 1, DONO_ID, NAO_ADMIN);

            verify(cartItemRepository).delete(item);
        }

        @Test
        @DisplayName("Segurança: NÃO deve deletar item do carrinho de outro usuário")
        void shouldNotDeleteOtherUsersItem() {
            when(cartRepository.findByIdAndUserIdAndAtivoTrue(1, OUTRO_USUARIO_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.deleteCartItem(100, 1, OUTRO_USUARIO_ID, NAO_ADMIN))
                    .isInstanceOf(CartNotFoundEx.class);

            verify(cartItemRepository, never()).delete(any(CartItem.class));
        }

        @Test
        @DisplayName("Deve lançar CartItemNotFoundEx e não deletar quando o item não existe")
        void shouldThrowWhenItemNotFound() {
            stubCarrinhoDoDono();
            when(cartItemRepository.findByIdAndCartId(100, 1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.deleteCartItem(100, 1, DONO_ID, NAO_ADMIN))
                    .isInstanceOf(CartItemNotFoundEx.class)
                    .hasMessage("Cart item not found");

            verify(cartItemRepository, never()).delete(any(CartItem.class));
        }

        @Test
        @DisplayName("Deve lançar CartNotFoundEx e não deletar quando o carrinho não está ativo")
        void shouldThrowWhenCartNotFound() {
            when(cartRepository.findByIdAndAtivoTrue(1)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cartItemService.deleteCartItem(100, 1, DONO_ID, ADMIN))
                    .isInstanceOf(CartNotFoundEx.class)
                    .hasMessage("Cart not found");

            verify(cartItemRepository, never()).delete(any(CartItem.class));
        }
    }
}
