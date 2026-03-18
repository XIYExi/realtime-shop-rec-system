package com.rec.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rec.auth.domain.SysUserDO;
import com.rec.auth.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Spring Security UserDetailsService 实现
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper sysUserMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUserDO user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUserDO>()
                        .eq(SysUserDO::getUsername, username)
                        .eq(SysUserDO::getStatus, 1)
        );

        if (user == null) {
            throw new UsernameNotFoundException("用户不存在或已禁用: " + username);
        }

        // 解析角色
        List<SimpleGrantedAuthority> authorities = Arrays.stream(
                        user.getRoles() == null ? new String[]{"ROLE_USER"} : user.getRoles().split(",")
                )
                .map(String::trim)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        return User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .build();
    }
}
