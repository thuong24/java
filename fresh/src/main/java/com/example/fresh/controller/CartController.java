package com.example.fresh.controller;

import com.example.fresh.dto.CartDto;
import com.example.fresh.dto.CartItemDto;
import com.example.fresh.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/carts")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping
    public ResponseEntity<CartDto> createCart(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String sessionId,
            @Valid @RequestBody CartItemDto cartItemDto) {
        CartDto createdCart = cartService.createCart(userId, sessionId, cartItemDto);
        return ResponseEntity.ok(createdCart);
    }

    @GetMapping
    public ResponseEntity<CartDto> getCart(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String sessionId) {
        CartDto cartDto = cartService.getCart(userId, sessionId);
        return ResponseEntity.ok(cartDto);
    }

    @GetMapping("/n/guest")
    public ResponseEntity<CartDto> getCartBySessionId(@RequestParam String sessionId) {
        CartDto cartDto = cartService.getCartBySessionId(sessionId);
        return ResponseEntity.ok(cartDto);
    }

    @PostMapping("/n/{cartId}/items")
    public ResponseEntity<CartDto> addItemToCart(@PathVariable Long cartId, @Valid @RequestBody CartItemDto cartItemDto) {
        CartDto updatedCart = cartService.addItemToCart(cartId, cartItemDto);
        return ResponseEntity.ok(updatedCart);
    }

    @PutMapping("/n/{cartId}/items/{cartItemId}")
    public ResponseEntity<CartDto> updateCartItem(
            @PathVariable Long cartId,
            @PathVariable Long cartItemId,
            @Valid @RequestBody CartItemDto cartItemDto,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String sessionId) {
        CartDto updatedCart = cartService.updateCartItem(cartId, cartItemId, cartItemDto, userId, sessionId);
        return ResponseEntity.ok(updatedCart);
    }

    @DeleteMapping("/n/{cartId}/items/{cartItemId}")
    public ResponseEntity<Void> removeItemFromCart(
            @PathVariable Long cartId,
            @PathVariable Long cartItemId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String sessionId) {
        cartService.removeItemFromCart(cartId, cartItemId, userId, sessionId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/n/{cartId}/clear")
    public ResponseEntity<Void> clearCart(@PathVariable Long cartId) {
        cartService.clearCart(cartId);
        return ResponseEntity.noContent().build();
    }
}