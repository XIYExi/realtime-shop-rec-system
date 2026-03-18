package com.rec.gateway.filter;

import com.rec.common.utils.JwtUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;

/**
 * JWT 鉴权全局过滤器
 * 白名单路径直接放行，其他路径校验 JWT 并透传 userId 到下游
 */
@Slf4j
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    /** 白名单路径（无需鉴权） */
    private static final List<String> WHITE_LIST = Arrays.asList(
            "/auth/login",
            "/auth/logout",
            "/auth/validate",
            "/actuator/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/webjars/**"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 白名单放行
        for (String pattern : WHITE_LIST) {
            if (PATH_MATCHER.match(pattern, path)) {
                return chain.filter(exchange);
            }
        }

        // 获取 Authorization 请求头
        String authHeader = request.getHeaders().getFirst(JwtUtils.HEADER_AUTH);
        if (authHeader == null || authHeader.isBlank()) {
            log.warn("请求路径 {} 未携带 Token", path);
            return unauthorized(exchange);
        }

        // 解析 Token
        String token = JwtUtils.extractToken(authHeader);
        if (!JwtUtils.validateToken(token)) {
            log.warn("请求路径 {} Token 无效或已过期", path);
            return unauthorized(exchange);
        }

        // 提取 userId 并透传到下游 Header
        Long userId = JwtUtils.getUserId(token);
        String username = JwtUtils.getUsername(token);

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", String.valueOf(userId))
                .header("X-Username", username)
                .build();

        log.debug("鉴权通过: path={}, userId={}, username={}", path, userId, username);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return -100;
    }

    /**
     * 返回 401 Unauthorized
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }
}
