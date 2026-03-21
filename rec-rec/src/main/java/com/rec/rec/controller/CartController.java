package com.rec.rec.controller;

import com.rec.common.core.R;
import com.rec.rec.domain.DTO.CartDTO;
import com.rec.rec.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "购物车接口")
@RestController
@RequestMapping("/rec/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "获取用户的购物车列表")
    @GetMapping("/list")
    public R<List<CartDTO>> getCartList(@RequestParam("userId") Long userId) {
        return R.ok(cartService.getCartList(userId));
    }

    @Operation(summary = "添加商品到购物车")
    @PostMapping("/add")
    public R<Void> addToCart(
            @RequestParam("userId") Long userId,
            @RequestParam("productId") Long productId,
            @RequestParam(value = "quantity", defaultValue = "1") Integer quantity) {
        cartService.addToCart(userId, productId, quantity);
        return R.ok();
    }

    @Operation(summary = "更新购物车商品数量")
    @PutMapping("/update")
    public R<Void> updateCartQuantity(
            @RequestParam("id") Long id,
            @RequestParam("quantity") Integer quantity) {
        cartService.updateCartQuantity(id, quantity);
        return R.ok();
    }

    @Operation(summary = "移除购物车商品")
    @DeleteMapping("/remove/{id}")
    public R<Void> removeFromCart(@PathVariable("id") Long id) {
        cartService.removeFromCart(id);
        return R.ok();
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping("/clear")
    public R<Void> clearCart(@RequestParam("userId") Long userId) {
        cartService.clearCart(userId);
        return R.ok();
    }

    @Operation(summary = "购物车结算", description = "直接生成购买记录，无需真实支付")
    @PostMapping("/checkout")
    public R<Void> checkout(
            @RequestParam("userId") Long userId,
            @RequestBody List<Long> cartIds) {
        cartService.checkout(userId, cartIds);
        return R.ok();
    }
}
