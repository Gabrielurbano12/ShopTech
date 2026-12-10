package com.br.ShopTech.service;

import com.br.ShopTech.database.model.Cart;
import com.br.ShopTech.database.model.CartItem;
import com.br.ShopTech.database.model.Product;
import com.br.ShopTech.database.repository.ICartItemRepository;
import com.br.ShopTech.database.repository.ICartRepository;
import com.br.ShopTech.database.repository.IProductRepository;
import com.br.ShopTech.dtoRequest.CartItemRequestDto;
import com.br.ShopTech.dtoRequest.CartRequestDto;
import com.br.ShopTech.dtoRequest.ItemProdutoDto;
import com.br.ShopTech.dtoResponse.AlterarItemDto;
import com.br.ShopTech.dtoResponse.CartItemResponseDto;
import com.br.ShopTech.dtoResponse.CartResponseDto;
import com.br.ShopTech.exceptionNotFound.BadRequestEx;
import com.br.ShopTech.exceptionNotFound.CartItemNotFoundEx;
import com.br.ShopTech.exceptionNotFound.CartNotFoundEx;
import com.br.ShopTech.exceptionNotFound.ProductNotFoundEx;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CartItemService {

    private final ICartItemRepository cartItemRepository;
    private final ICartRepository cartRepository;
    private final IProductRepository productRepository;

    // Criando item carrinho
    @Transactional
    public List<CartItemResponseDto> createItemCart(Integer cartId, CartItemRequestDto dto, Integer userId) throws BadRequestException, CartNotFoundEx {
        // Garante que exista carrinho
        Cart cart = findActiveCart(cartId,userId,false);

        if (dto.getItens() == null || dto.getItens().isEmpty()) {
            throw new BadRequestEx("The item list is empty");
        }
        validateRequestItems(dto.getItens());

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
    public CartItemResponseDto updateItem(Integer cartId,Integer cartItemId, AlterarItemDto dto, Integer userId, boolean isAdmin) throws BadRequestException, CartItemNotFoundEx, CartNotFoundEx {
        findItemForUser(cartId, userId,cartItemId,isAdmin);
        CartItem item = findItemForUser(cartId,cartItemId,userId,isAdmin);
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

    // Busca carrinho ativo
    private Cart findActiveCart(Integer cartId, Integer userId, boolean isAdmin) throws CartNotFoundEx {
        return (isAdmin
                ? cartRepository.findByIdAndAtivoTrue(cartId)
                : cartRepository.findByIdAndUserIdAndAtivoTrue(cartId, userId))
                .orElseThrow(() -> new CartNotFoundEx("Cart Not Found"));
    }

    // Busca todos os itens em formato Page
    @Transactional(readOnly = true)
    public Page<CartItemResponseDto> getAllCartItens(Integer cartId,Pageable pageable) {
        return cartItemRepository.findByCartId(pageable, cartId)
                .map(this::toResponse);

    }

    @Transactional(readOnly = true)
    public CartItemResponseDto getCartItemById(Integer id, Integer cartId, Integer userId, boolean isAdmin)
            throws CartNotFoundEx, CartItemNotFoundEx {
        return toResponse(findItemForUser(id, cartId, userId, isAdmin));
    }

    // Deleta um item do carrinho
    @Transactional
    public void deleteCartItem(Integer id, Integer cartId, Integer userId, boolean isAdmin) throws CartItemNotFoundEx, CartNotFoundEx {
        cartItemRepository.delete(findItemForUser(id,cartId,userId,isAdmin));
    }

    private CartItem findItemForUser(Integer id, Integer cartId, Integer userId, boolean isAdmin) throws CartNotFoundEx, CartItemNotFoundEx {
        findActiveCart(cartId, userId, isAdmin); // dono e carrinho ativo
        return cartItemRepository.findByIdAndCartId(id, cartId)
                .orElseThrow(() -> new CartItemNotFoundEx("Item do carrinho não encontrado"));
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
                cartItem.getProduct().getId(),
                cartItem.getProduct().getProduto(),
                cartItem.getQuantidade(),
                cartItem.getPrecoUnitario(),
                cartItem.getSubtotal()
        );
    }
}