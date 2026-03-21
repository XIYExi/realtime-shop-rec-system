package com.rec.auth;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码测试工具
 * 用于验证密码匹配和生成新的密码哈希
 */
public class PasswordTest {

    public static void main(String[] args) {
        // 创建 DelegatingPasswordEncoder
        PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

        // 数据库中存储的密码（从日志中获取）
        String dbPassword = "{bcrypt}$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2";

        // 测试密码
        String testPassword = "123456";

        System.out.println("===== 密码验证测试 =====");
        System.out.println("数据库密码: " + dbPassword);
        System.out.println("测试密码: " + testPassword);

        // 测试匹配
        boolean matches = passwordEncoder.matches(testPassword, dbPassword);
        System.out.println("匹配结果: " + matches);

        // 生成新的密码哈希（用于更新数据库）
        System.out.println("\n===== 生成新的密码哈希 =====");
        String newEncodedPassword = passwordEncoder.encode(testPassword);
        System.out.println("123456 的新哈希值: " + newEncodedPassword);

        // 验证新生成的密码
        boolean newMatches = passwordEncoder.matches(testPassword, newEncodedPassword);
        System.out.println("新哈希验证结果: " + newMatches);

        // 生成另一个测试（确认一致性）
        System.out.println("\n===== 再次生成（确认每次结果不同） =====");
        String anotherEncoded = passwordEncoder.encode(testPassword);
        System.out.println("123456 的另一次哈希: " + anotherEncoded);
        System.out.println("两次哈希是否相同: " + newEncodedPassword.equals(anotherEncoded));
        System.out.println("另一次哈希验证结果: " + passwordEncoder.matches(testPassword, anotherEncoded));
    }
}
