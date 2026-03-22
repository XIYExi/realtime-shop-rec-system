package com.rec.rec.domain.DTO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FavoriteDTO {
    private Long id;
    private Long userId;
    private Long productId;
    private ProductDTO product;
    private LocalDateTime createTime;
}
