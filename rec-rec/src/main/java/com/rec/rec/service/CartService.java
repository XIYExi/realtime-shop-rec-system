package com.rec.rec.service;

import com.rec.rec.domain.DTO.CartDTO;

import java.util.List;

public interface CartService {
    List<CartDTO> getCartList(Long userId);
    void addToCart(Long userId, Long productId, Integer quantity);
    void updateCartQuantity(Long id, Integer quantity);
    void removeFromCart(Long id);
    void clearCart(Long userId);
    void checkout(Long userId, List<Long> cartIds);
}
