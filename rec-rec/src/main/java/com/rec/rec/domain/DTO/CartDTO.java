package com.rec.rec.domain.DTO;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CartDTO {
    private Long id;
    private Long userId;
    private Long productId;
    private Integer quantity;
    private ProductDTO product;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
