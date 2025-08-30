package com.example.fresh.service;

import com.example.fresh.dto.CartDto;
import com.example.fresh.dto.CartItemDto;

public interface CartService {
    CartDto createCart(Long userId, String sessionId, CartItemDto cartItemDto);
    CartDto createGuestCart(String sessionId);
    CartDto getCart(Long userId, String sessionId);
    CartDto getCartById(Long id);
    CartDto getCartByUserId(Long userId);
    CartDto getCartBySessionId(String sessionId);
    CartDto addItemToCart(Long cartId, CartItemDto cartItemDto);
    CartDto updateCartItem(Long cartId, Long cartItemId, CartItemDto cartItemDto, Long userId, String sessionId);
    void removeItemFromCart(Long cartId, Long cartItemId, Long userId, String sessionId);
    void clearCart(Long cartId);
    CartDto mergeGuestCartToUserCart(String sessionId, Long userId);
}