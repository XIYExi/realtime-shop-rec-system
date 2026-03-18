package com.rec.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应 DTO
 */
@Data
@AllArgsConstructor
@Schema(description = "登录响应")
public class LoginDTO {

    @Schema(description = "JWT Token")
    private String token;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "Token 类型", example = "Bearer")
    private String tokenType;

    public LoginDTO(String token, Long userId, String username) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.tokenType = "Bearer";
    }
}
