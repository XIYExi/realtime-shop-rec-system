package com.rec.auth.controller;

import com.rec.auth.dto.LoginDTO;
import com.rec.auth.dto.LoginReq;
import com.rec.auth.service.AuthService;
import com.rec.common.core.R;
import com.rec.common.utils.JwtUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口
 */
@Tag(name = "认证管理", description = "登录/登出接口")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 用户登录
     *
     * @param req 登录请求（用户名+密码）
     * @return JWT Token 信息
     */
    @Operation(summary = "用户登录", description = "使用用户名和密码登录，返回 JWT Token")
    @PostMapping("/login")
    public R<LoginDTO> login(@Valid @RequestBody LoginReq req) {
        LoginDTO loginDTO = authService.login(req);
        return R.ok("登录成功", loginDTO);
    }

    /**
     * 用户登出
     *
     * @param authorization Authorization 请求头（Bearer Token）
     * @return 操作结果
     */
    @Operation(summary = "用户登出", description = "注销当前 Token（预留黑名单扩展）")
    @PostMapping("/logout")
    public R<Void> logout(
            @Parameter(description = "Authorization: Bearer <token>")
            @RequestHeader(value = JwtUtils.HEADER_AUTH, required = false) String authorization) {
        if (authorization != null) {
            authService.logout(authorization);
        }
        return R.ok("登出成功", null);
    }

    /**
     * 验证 Token 是否有效（内部接口，供 Gateway 调用）
     *
     * @param token JWT Token（不含 Bearer 前缀）
     * @return 是否有效
     */
    @Operation(summary = "验证 Token（内部）", description = "供网关验证 Token 合法性")
    @GetMapping("/validate")
    public R<Boolean> validate(
            @Parameter(description = "JWT Token") @RequestParam String token) {
        boolean valid = JwtUtils.validateToken(token);
        return R.ok(valid);
    }
}
