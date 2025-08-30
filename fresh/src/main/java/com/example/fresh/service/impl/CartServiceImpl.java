package com.example.fresh.service.impl;

import com.example.fresh.dto.CartDto;
import com.example.fresh.dto.CartItemDto;
import com.example.fresh.entity.Cart;
import com.example.fresh.entity.CartItem;
import com.example.fresh.entity.Product;
import com.example.fresh.entity.User;
import com.example.fresh.exception.CartNotFoundException;
import com.example.fresh.exception.InvalidCartDataException;
import com.example.fresh.exception.ProductNotFoundException;
import com.example.fresh.mapper.CartMapper;
import com.example.fresh.repository.CartItemRepository;
import com.example.fresh.repository.CartRepository;
import com.example.fresh.repository.ProductRepository;
import com.example.fresh.repository.IUserRepository;
import com.example.fresh.service.CartService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final IUserRepository userRepository;
    private final CartMapper cartMapper;

    public CartServiceImpl(CartRepository cartRepository, CartItemRepository cartItemRepository,
                           ProductRepository productRepository, IUserRepository userRepository,
                           CartMapper cartMapper) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.cartMapper = cartMapper;
    }

    @Override
    public CartDto createCart(Long userId, String sessionId, CartItemDto cartItemDto) {
        Cart cart;

        if (userId != null && sessionId != null && !sessionId.trim().isEmpty()) {
            Optional<Cart> existingCart = cartRepository.findBySessionId(sessionId);
            if (existingCart.isPresent()) {
                cart = existingCart.get();
                if (cart.getUser() == null) {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy người dùng với id: " + userId));
                    cart.setUser(user);
                    
                    cartRepository.save(cart);
                }
                // Nếu giỏ hàng đã có userId, không thay đổi userId
            } else {
                User user = userRepository.findById(userId)
                        .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy người dùng với id: " + userId));
                cart = new Cart();
                cart.setUser(user);
                cart.setSessionId(sessionId);

                cart = cartRepository.save(cart);
            }
        } else if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy người dùng với id: " + userId));
            Optional<Cart> existingUserCart = cartRepository.findByUserId(userId);
            if (existingUserCart.isPresent()) {
                cart = existingUserCart.get();
            } else {
                cart = new Cart();
                cart.setUser(user);
                cart = cartRepository.save(cart);
            }
        } else if (sessionId != null && !sessionId.trim().isEmpty()) {
            Optional<Cart> existingCart = cartRepository.findBySessionId(sessionId);
            if (existingCart.isPresent()) {
                cart = existingCart.get();
            } else {
                cart = new Cart();
                cart.setSessionId(sessionId);
                cart = cartRepository.save(cart);
            }
        } else {
            throw new InvalidCartDataException("Phải cung cấp userId hoặc sessionId");
        }

        // Thêm mục vào giỏ hàng
        if (cartItemDto != null) {
            validateCartItemData(cartItemDto);
            Product product = productRepository.findById(cartItemDto.getProductId().intValue())
                    .orElseThrow(() -> new ProductNotFoundException(cartItemDto.getProductId().intValue()));
            Optional<CartItem> existingItem = cartItemRepository.findByCartCartIdAndProductProductId(
                    cart.getCartId(), cartItemDto.getProductId().intValue());
            CartItem cartItem;
            if (existingItem.isPresent()) {
                cartItem = existingItem.get();
                cartItem.setQuantity(cartItem.getQuantity() + cartItemDto.getQuantity());
            } else {
                cartItem = cartMapper.toCartItemEntity(cartItemDto);
                cartItem.setCart(cart);
                cartItem.setProduct(product);
            }
            cartItemRepository.save(cartItem);
        }

        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cart.getCartId());
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto createGuestCart(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            throw new InvalidCartDataException("Session ID không được để trống");
        }
        Optional<Cart> existingCart = cartRepository.findBySessionId(sessionId);
        if (existingCart.isPresent()) {
            return cartMapper.toDto(existingCart.get(), cartItemRepository.findByCartCartId(existingCart.get().getCartId()));
        }
        Cart cart = new Cart();
        cart.setSessionId(sessionId);
        Cart savedCart = cartRepository.save(cart);
        return cartMapper.toDto(savedCart, cartItemRepository.findByCartCartId(savedCart.getCartId()));
    }

    @Override
    public CartDto getCart(Long userId, String sessionId) {
        Cart cart;
        if (userId != null) {
            cart = cartRepository.findByUserId(userId)
                    .orElseGet(() -> {
                        if (sessionId != null && !sessionId.trim().isEmpty()) {
                            return cartRepository.findBySessionId(sessionId)
                                    .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng với sessionId: " + sessionId));
                        }
                        throw new CartNotFoundException("Không tìm thấy giỏ hàng với userId: " + userId);
                    });
        } else if (sessionId != null && !sessionId.trim().isEmpty()) {
            cart = cartRepository.findBySessionId(sessionId)
                    .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng với sessionId: " + sessionId));
        } else {
            throw new InvalidCartDataException("Phải cung cấp userId hoặc sessionId");
        }
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cart.getCartId());
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto getCartById(Long id) {
        Cart cart = cartRepository.findById(id)
                .orElseThrow(() -> new CartNotFoundException(id));
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(id);
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto getCartByUserId(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng cho người dùng với id: " + userId));
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cart.getCartId());
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto getCartBySessionId(String sessionId) {
        Cart cart = cartRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng với session id: " + sessionId));
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cart.getCartId());
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto addItemToCart(Long cartId, CartItemDto cartItemDto) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));
        validateCartItemData(cartItemDto);
        Product product = productRepository.findById(cartItemDto.getProductId().intValue())
                .orElseThrow(() -> new ProductNotFoundException(cartItemDto.getProductId().intValue()));
        
        Optional<CartItem> existingItem = cartItemRepository.findByCartCartIdAndProductProductId(cartId, cartItemDto.getProductId().intValue());
        CartItem cartItem;
        if (existingItem.isPresent()) {
            cartItem = existingItem.get();
            cartItem.setQuantity(cartItem.getQuantity() + cartItemDto.getQuantity());
        } else {
            cartItem = cartMapper.toCartItemEntity(cartItemDto);
            cartItem.setCart(cart);
            cartItem.setProduct(product);
        }
        
        cartItemRepository.save(cartItem);
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cartId);
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public CartDto updateCartItem(Long cartId, Long cartItemId, CartItemDto cartItemDto, Long userId, String sessionId) {
        Cart cart = validateCart(cartId, userId, sessionId);
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy mục giỏ hàng với id: " + cartItemId));
        if (!cartItem.getCart().getCartId().equals(cartId)) {
            throw new InvalidCartDataException("Mục giỏ hàng không thuộc về giỏ hàng này");
        }
        validateCartItemData(cartItemDto);
        Product product = productRepository.findById(cartItemDto.getProductId().intValue())
                .orElseThrow(() -> new ProductNotFoundException(cartItemDto.getProductId().intValue()));
        
        cartItem.setProduct(product);
        cartItem.setQuantity(cartItemDto.getQuantity());
        cartItemRepository.save(cartItem);
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cartId);
        return cartMapper.toDto(cart, cartItems);
    }

    @Override
    public void removeItemFromCart(Long cartId, Long cartItemId, Long userId, String sessionId) {
        Cart cart = validateCart(cartId, userId, sessionId);
        CartItem cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy mục giỏ hàng với id: " + cartItemId));
        if (!cartItem.getCart().getCartId().equals(cartId)) {
            throw new InvalidCartDataException("Mục giỏ hàng không thuộc về giỏ hàng này");
        }
        cartItemRepository.delete(cartItem);
    }

    @Override
    public void clearCart(Long cartId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));
        cartItemRepository.deleteAll(cartItemRepository.findByCartCartId(cartId));
        cartRepository.delete(cart);
    }

    @Override
    public CartDto mergeGuestCartToUserCart(String sessionId, Long userId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            throw new InvalidCartDataException("Session ID không được để trống");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCartDataException("Không tìm thấy người dùng với id: " + userId));
        
        Optional<Cart> guestCartOpt = cartRepository.findBySessionId(sessionId);
        Cart userCart = cartRepository.findByUserId(userId).orElseGet(() -> {
            Cart newCart = new Cart();
            newCart.setUser(user);
            return cartRepository.save(newCart);
        });

        if (guestCartOpt.isPresent()) {
            Cart guestCart = guestCartOpt.get();
            List<CartItem> guestItems = cartItemRepository.findByCartCartId(guestCart.getCartId());
            for (CartItem guestItem : guestItems) {
                Optional<CartItem> existingUserItem = cartItemRepository.findByCartCartIdAndProductProductId(
                        userCart.getCartId(), guestItem.getProduct().getProductId());
                CartItem userItem;
                if (existingUserItem.isPresent()) {
                    userItem = existingUserItem.get();
                    userItem.setQuantity(userItem.getQuantity() + guestItem.getQuantity());
                } else {
                    userItem = new CartItem();
                    userItem.setCart(userCart);
                    userItem.setProduct(guestItem.getProduct());
                    userItem.setQuantity(guestItem.getQuantity());
                }
                cartItemRepository.save(userItem);
            }
            cartItemRepository.deleteAll(guestItems);
            cartRepository.delete(guestCart);
        }

        List<CartItem> userCartItems = cartItemRepository.findByCartCartId(userCart.getCartId());
        return cartMapper.toDto(userCart, userCartItems);
    }

    private void validateCartData(CartDto cartDto) {
        if (cartDto.getUserId() == null) {
            throw new InvalidCartDataException("ID người dùng không được để trống");
        }
    }

    private void validateCartItemData(CartItemDto cartItemDto) {
        if (cartItemDto.getProductId() == null) {
            throw new InvalidCartDataException("ID sản phẩm không được để trống");
        }
        if (cartItemDto.getQuantity() == null || cartItemDto.getQuantity() <= 0) {
            throw new InvalidCartDataException("Số lượng phải lớn hơn 0");
        }
    }

    private Cart validateCart(Long cartId, Long userId, String sessionId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new CartNotFoundException(cartId));
        if (userId != null) {
            Cart userCart = cartRepository.findByUserId(userId)
                    .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng với userId: " + userId));
            if (!userCart.getCartId().equals(cartId)) {
                throw new InvalidCartDataException("Giỏ hàng không thuộc về người dùng này");
            }
        } else if (sessionId != null && !sessionId.trim().isEmpty()) {
            Cart sessionCart = cartRepository.findBySessionId(sessionId)
                    .orElseThrow(() -> new CartNotFoundException("Không tìm thấy giỏ hàng với sessionId: " + sessionId));
            if (!sessionCart.getCartId().equals(cartId)) {
                throw new InvalidCartDataException("Giỏ hàng không thuộc về session này");
            }
        } else {
            throw new InvalidCartDataException("Phải cung cấp userId hoặc sessionId");
        }
        return cart;
    }
}