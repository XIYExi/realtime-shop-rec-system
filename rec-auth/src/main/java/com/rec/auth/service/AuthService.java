package com.rec.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rec.auth.domain.SysUserDO;
import com.rec.auth.dto.LoginDTO;
import com.rec.auth.dto.LoginReq;
import com.rec.auth.mapper.SysUserMapper;
import com.rec.common.exception.ServiceException;
import com.rec.common.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 认证 Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 登录，返回 JWT Token
     *
     * @param req 登录请求
     * @return 登录响应（含 token）
     */
    public LoginDTO login(LoginReq req) {
        log.info("登录请求: username={}", req.getUsername());
        
        // 查询用户
        SysUserDO user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUserDO>()
                        .eq(SysUserDO::getUsername, req.getUsername())
                        .eq(SysUserDO::getStatus, 1)
        );

        if (user == null) {
            log.warn("用户不存在: username={}", req.getUsername());
            throw new ServiceException(401, "用户名或密码错误");
        }

        log.info("查询到用户: id={}, username={}, password={}", user.getId(), user.getUsername(), user.getPassword());
        log.info("请求密码: {}", req.getPassword());
        
        // 校验密码
        boolean matches = passwordEncoder.matches(req.getPassword(), user.getPassword());
        log.info("密码匹配结果: {}", matches);
        
        if (!matches) {
            throw new ServiceException(401, "用户名或密码错误");
        }

        // 生成 Token
        String token = JwtUtils.generateToken(user.getId(), user.getUsername());
        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());

        return new LoginDTO(token, user.getId(), user.getUsername());
    }

    /**
     * 登出（JWT 无状态，这里预留扩展，如加黑名单）
     *
     * @param token JWT Token
     */
    public void logout(String token) {
        // 预留：可将 token 加入 Redis 黑名单
        String pureToken = JwtUtils.extractToken(token);
        Long userId = JwtUtils.getUserId(pureToken);
        log.info("用户登出: userId={}", userId);
    }
}
