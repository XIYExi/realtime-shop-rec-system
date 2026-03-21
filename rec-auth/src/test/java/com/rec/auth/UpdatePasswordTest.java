package com.rec.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rec.auth.domain.SysUserDO;
import com.rec.auth.mapper.SysUserMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码更新工具
 * 查询 admin 用户并更新密码为 123456
 */
@SpringBootApplication(scanBasePackages = {"com.rec.auth", "com.rec.common"})
public class UpdatePasswordTest {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(UpdatePasswordTest.class, args);

        try {
            SysUserMapper sysUserMapper = context.getBean(SysUserMapper.class);
            PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

            System.out.println("===== 查询 admin 用户 =====");

            // 查询 admin 用户
            SysUserDO user = sysUserMapper.selectOne(
                    new LambdaQueryWrapper<SysUserDO>()
                            .eq(SysUserDO::getUsername, "admin")
            );

            if (user == null) {
                System.out.println("错误：admin 用户不存在！");
                return;
            }

            System.out.println("查询到用户:");
            System.out.println("  ID: " + user.getId());
            System.out.println("  用户名: " + user.getUsername());
            System.out.println("  当前密码: " + user.getPassword());
            System.out.println("  昵称: " + user.getNickname());
            System.out.println("  角色: " + user.getRoles());
            System.out.println("  状态: " + user.getStatus());

            // 生成新密码
            String newPassword = passwordEncoder.encode("123456");
            System.out.println("\n===== 生成新密码 =====");
            System.out.println("新密码哈希: " + newPassword);

            // 验证新密码
            boolean verify = passwordEncoder.matches("123456", newPassword);
            System.out.println("新密码验证: " + verify);

            // 更新密码
            System.out.println("\n===== 更新数据库 =====");
            int result = sysUserMapper.update(
                    null,
                    new LambdaUpdateWrapper<SysUserDO>()
                            .eq(SysUserDO::getId, user.getId())
                            .set(SysUserDO::getPassword, newPassword)
            );

            if (result > 0) {
                System.out.println("密码更新成功！");

                // 验证更新后的密码
                SysUserDO updatedUser = sysUserMapper.selectById(user.getId());
                System.out.println("更新后的密码: " + updatedUser.getPassword());

                // 测试匹配
                boolean matches = passwordEncoder.matches("123456", updatedUser.getPassword());
                System.out.println("密码匹配测试: " + matches);
            } else {
                System.out.println("密码更新失败！");
            }

        } catch (Exception e) {
            System.err.println("执行出错: " + e.getMessage());
            e.printStackTrace();
        } finally {
            context.close();
            System.exit(0);
        }
    }
}
