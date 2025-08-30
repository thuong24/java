package com.example.fresh.mapper;

import com.example.fresh.dto.CartDto;
import com.example.fresh.dto.CartItemDto;
import com.example.fresh.entity.Cart;
import com.example.fresh.entity.CartItem;
import com.example.fresh.repository.ProductImageRepository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class CartMapper {

    private final ProductImageRepository productImageRepository;

    public CartMapper(ProductImageRepository productImageRepository) {
        this.productImageRepository = productImageRepository;
    }

    public CartDto toDto(Cart cart, List<CartItem> cartItems) {
        CartDto dto = new CartDto();
        dto.setCartId(cart.getCartId());
        dto.setUserId(cart.getUser() != null ? cart.getUser().getId() : null);
        dto.setSessionId(cart.getSessionId());
        dto.setCreatedAt(cart.getCreatedAt());
        dto.setUpdatedAt(cart.getUpdatedAt());
        if (cartItems != null) {
            dto.setItems(cartItems.stream().map(this::toCartItemDto).toList());
            dto.setTotalPrice(calculateTotalPrice(cartItems));
        }
        return dto;
    }

    public Cart toEntity(CartDto dto) {
        Cart cart = new Cart();
        cart.setCartId(dto.getCartId());
        cart.setSessionId(dto.getSessionId());
        cart.setCreatedAt(dto.getCreatedAt());
        cart.setUpdatedAt(dto.getUpdatedAt());
        return cart;
    }

    public CartItemDto toCartItemDto(CartItem cartItem) {
        CartItemDto dto = new CartItemDto();
        dto.setId(cartItem.getCartItemId());
        dto.setCartId(cartItem.getCart().getCartId());
        dto.setProductId(cartItem.getProduct().getProductId().longValue());
        dto.setQuantity(cartItem.getQuantity());
        dto.setProductName(cartItem.getProduct().getName()); 
        dto.setPrice(cartItem.getProduct().getPrice());
        productImageRepository.findByProductProductIdAndIsPrimaryTrue(cartItem.getProduct().getProductId())
                .ifPresent(image -> dto.setImageUrl(image.getImageUrl()));
        return dto;
    }

    public CartItem toCartItemEntity(CartItemDto dto) {
        CartItem cartItem = new CartItem();
        cartItem.setCartItemId(dto.getId());
        cartItem.setQuantity(dto.getQuantity());
        return cartItem;
    }

    private BigDecimal calculateTotalPrice(List<CartItem> cartItems) {
        return cartItems.stream()
                .map(item -> item.getProduct().getPrice()
                        .multiply(new BigDecimal(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}