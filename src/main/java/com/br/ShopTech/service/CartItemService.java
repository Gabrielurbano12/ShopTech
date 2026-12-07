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
import lombok.AllArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@AllArgsConstructor
public class CartItemService {

    private ICartItemRepository cartItemRepository;
    private ICartRepository cartRepository;
    private IProductRepository productRepository;

    // Criando item carrinho
    @Transactional
    public List<CartItemResponseDto> createItemCart(CartItemRequestDto dto) throws BadRequestException, CartNotFoundEx {
        // Garante que exista carrinho
        Cart cart = findActiveCart(dto.getCartId());

        // Barra caso chegue vazia lista de itens
        if(dto.getItens().isEmpty()){
            throw new BadRequestEx("There are no items in the cart");
        }

        validateRequestItems(dto.getItens());

        // Cria item e adiciona ao carrinho
        List<CartItemResponseDto> created = new ArrayList<>();
        for (ItemProdutoDto i : dto.getItens()) {
            created.add(createItem(cart, i));
        }
        return created;
    }

    // Valida itens de entrada
    private void validateRequestItems(List<ItemProdutoDto> itens) {
        Set<Integer> ids = new HashSet<>();
        for (ItemProdutoDto i : itens) {
            if (i.getProductId() == null) {
                throw new BadRequestEx("Product id is required");
            }
            if (!ids.add(i.getProductId())) {
                throw new BadRequestEx("Product " + i.getProductId() + " is repeated in the request");
            }
            validateQuantity(i.getQuantidade());
        }
    }

    // Adiciona item ao itemCarrinho
    private CartItemResponseDto createItem(Cart cart, ItemProdutoDto i) throws BadRequestException, ProductNotFoundEx {
        Product product = productRepository.findByIdAndAtivoTrue(i.getProductId())
                .orElseThrow(() -> new ProductNotFoundEx(
                        "Product Not Found"));

        Optional<CartItem> itemExistente =
                cartItemRepository.findByCartIdAndProductId(
                        cart.getId(),
                        i.getProductId()
                );

        // Nao adiociona itens iguais ao carrinho
        if (itemExistente.isPresent()) {
            throw new BadRequestEx("Este produto já está no carrinho");
        }

        // Cria item
        CartItem cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantidade(i.getQuantidade());
        cartItem.setPrecoUnitario(product.getPreco());
        cartItem.setSubtotal(calculateSubtotal(product.getPreco(), i.getQuantidade()));

        return toResponse(cartItemRepository.save(cartItem));
    }

    // Alterar um item
    @Transactional
    public CartItemResponseDto updateItem(Integer cartId, Integer itemId, AlterarItemDto dto) throws BadRequestException, CartItemNotFoundEx {
        CartItem item = findItemInCart(itemId, cartId);

        // altarando o produto
        if (dto.productId() != null && !dto.productId().equals(item.getProduct().getId())) {
            Product novo = productRepository.findByIdAndAtivoTrue(dto.productId())
                    .orElseThrow(() -> new ProductNotFoundEx("Product Not Found"));

            if (cartItemRepository.existsByCartIdAndProductId(cartId, novo.getId())) {
                throw new BadRequestEx("Este produto já está no carrinho");
            }
            item.setProduct(novo);
        }

        // alterar a quantidade
        if (dto.quantidade() != null) {
            validateQuantity(dto.quantidade());
            item.setQuantidade(dto.quantidade());
        }

        // Altera e recalcu-la o subtotal
        item.setPrecoUnitario(item.getProduct().getPreco());
        item.setSubtotal(calculateSubtotal(item.getPrecoUnitario(), item.getQuantidade()));

        return toResponse(item);
    }

    // Busca item no carrinho
    private CartItem findItemInCart(Integer id, Integer cartId) throws CartItemNotFoundEx {
        return cartItemRepository.findByIdAndCartId(id,cartId)
                .orElseThrow(()->new CartItemNotFoundEx("Item Cart Not Found"));
    }

    // Busca carrinho ativo
    private Cart findActiveCart(Integer cartId) throws CartNotFoundEx {
        return cartRepository.findByIdAndAtivoTrue(cartId)
                .orElseThrow(() -> new CartNotFoundEx("Cart Not Found"));
    }

    // Busca todos os itens em formato Page
    @Transactional(readOnly = true)
    public Page<CartItemResponseDto> getAllCartItens(Integer cartId,Pageable pageable) {
        return cartItemRepository.findByCartId(pageable, cartId)
                .map(this::toResponse);

    }

    // Busca item do carrinho pelo id
    @Transactional(readOnly = true)
    public CartItemResponseDto getCartItemById(Integer id, Integer cartId) throws CartItemNotFoundEx {
        return toResponse(findItemInCart(id,cartId));

    }

    // Deleta um item do carrinho
    @Transactional
    public void deleteCartItem(Integer id, Integer cartId) throws CartItemNotFoundEx, CartNotFoundEx {
        CartItem cartItem = findItemInCart(id, cartId);
        findActiveCart(cartId);
        cartItemRepository.delete(cartItem);

    }

    // Valida quantidade
    private void validateQuantity(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) {
            throw new BadRequestEx("Quantity must be greater than zero");
        }
    }

    // Calcula subtotal
    private BigDecimal calculateSubtotal(BigDecimal precoUnitario, Integer quantidade) {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    // Expoe todas as informacoes do item carrinho
    private CartItemResponseDto toResponse(CartItem cartItem) {
        return new CartItemResponseDto(
                cartItem.getId(),
                cartItem.getCart().getId(),
                cartItem.getProduct(),
                cartItem.getQuantidade(),
                cartItem.getPrecoUnitario(),
                cartItem.getSubtotal()
        );
    }
}