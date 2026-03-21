package com.rec.rec.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rec.rec.domain.DO.CartDO;
import com.rec.rec.domain.DO.PurchaseRecordDO;
import com.rec.rec.domain.DTO.CartDTO;
import com.rec.rec.domain.DTO.ProductDTO;
import com.rec.rec.mapper.CartMapper;
import com.rec.rec.mapper.PurchaseRecordMapper;
import com.rec.rec.service.CartService;
import com.rec.rec.service.RecService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartMapper cartMapper;
    private final PurchaseRecordMapper purchaseRecordMapper;
    private final RecService recService;

    @Override
    public List<CartDTO> getCartList(Long userId) {
        List<CartDO> cartList = cartMapper.selectList(new LambdaQueryWrapper<CartDO>().eq(CartDO::getUserId, userId));
        List<CartDTO> result = new ArrayList<>();
        for (CartDO cartDO : cartList) {
            CartDTO dto = new CartDTO();
            dto.setId(cartDO.getId());
            dto.setUserId(cartDO.getUserId());
            dto.setProductId(cartDO.getProductId());
            dto.setQuantity(cartDO.getQuantity());
            dto.setCreateTime(cartDO.getCreateTime());
            dto.setUpdateTime(cartDO.getUpdateTime());
            
            // 获取商品详情
            ProductDTO productDTO = recService.selectProductById(cartDO.getProductId());
            dto.setProduct(productDTO);
            result.add(dto);
        }
        return result;
    }

    @Override
    public void addToCart(Long userId, Long productId, Integer quantity) {
        CartDO existingCart = cartMapper.selectOne(new LambdaQueryWrapper<CartDO>()
                .eq(CartDO::getUserId, userId)
                .eq(CartDO::getProductId, productId));
        if (existingCart != null) {
            existingCart.setQuantity(existingCart.getQuantity() + quantity);
            cartMapper.updateById(existingCart);
        } else {
            CartDO newCart = new CartDO();
            newCart.setUserId(userId);
            newCart.setProductId(productId);
            newCart.setQuantity(quantity);
            cartMapper.insert(newCart);
        }
    }

    @Override
    public void updateCartQuantity(Long id, Integer quantity) {
        if (quantity <= 0) {
            cartMapper.deleteById(id);
        } else {
            CartDO cartDO = new CartDO();
            cartDO.setId(id);
            cartDO.setQuantity(quantity);
            cartMapper.updateById(cartDO);
        }
    }

    @Override
    public void removeFromCart(Long id) {
        cartMapper.deleteById(id);
    }

    @Override
    public void clearCart(Long userId) {
        cartMapper.delete(new LambdaQueryWrapper<CartDO>().eq(CartDO::getUserId, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkout(Long userId, List<Long> cartIds) {
        if (cartIds == null || cartIds.isEmpty()) return;
        
        List<CartDO> carts = cartMapper.selectBatchIds(cartIds);
        for (CartDO cart : carts) {
            // 确保是该用户的购物车项
            if (!cart.getUserId().equals(userId)) continue;

            ProductDTO product = recService.selectProductById(cart.getProductId());
            BigDecimal price = BigDecimal.ZERO;
            if (product != null) {
                price = product.getDiscountedPrice() != null ? product.getDiscountedPrice() : product.getOriginalPrice();
                if (price == null) price = BigDecimal.ZERO;
            }

            PurchaseRecordDO record = new PurchaseRecordDO();
            record.setUserId(userId);
            record.setProductId(cart.getProductId());
            record.setQuantity(cart.getQuantity());
            record.setPrice(price);
            record.setCreateTime(LocalDateTime.now());
            purchaseRecordMapper.insert(record);

            // 购买后删除购物车项
            cartMapper.deleteById(cart.getId());
        }
    }
}
