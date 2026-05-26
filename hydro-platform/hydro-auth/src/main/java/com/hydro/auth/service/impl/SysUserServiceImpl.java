package com.hydro.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.auth.entity.SysRole;
import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.entity.SysUser;
import com.hydro.auth.mapper.SysTenantMapper;
import com.hydro.auth.mapper.SysUserMapper;
import com.hydro.auth.service.SysRoleService;
import com.hydro.auth.service.SysUserService;
import com.hydro.common.service.RedisService;
import com.hydro.common.utils.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);
    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private final JwtUtils jwtUtils;
    private final RedisService redisService;

    public SysUserServiceImpl(JwtUtils jwtUtils, RedisService redisService) {
        this.jwtUtils = jwtUtils;
        this.redisService = redisService;
    }

    @Autowired
    private SysTenantMapper sysTenantMapper;

    @Autowired
    private SysRoleService sysRoleService;

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCKOUT_SECONDS = 300; // 5 minutes

    @Override
    public String login(String username, String password) {
        // 1. 检查账号是否被锁定
        String lockKey = "login:lock:" + username;
        if (redisService.hasKey(lockKey)) {
            throw new RuntimeException("账号已被锁定，请稍后重试");
        }

        // 2. 查询用户
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        SysUser user = baseMapper.selectOne(queryWrapper);

        if (user == null) {
            recordFailedAttempt(username);
            throw new RuntimeException("账号不存在！");
        }

        boolean isMatch = encoder.matches(password, user.getPassword());
        if (!isMatch) {
            recordFailedAttempt(username);
            throw new RuntimeException("密码错误！");
        }

        // 3. 登录成功，清除失败计数
        redisService.delete("login:fail:" + username);

        // 4. 生成 Token
        String roleCode = resolveRoleCode(user.getRoleId(), user.getId());
        String enterpriseType = resolveEnterpriseType(user.getTenantId());

        com.hydro.common.context.UserContext.LoginUser loginUser = new com.hydro.common.context.UserContext.LoginUser(
            user.getId(), user.getTenantId(), user.getUsername(), roleCode, enterpriseType);

        String token = jwtUtils.generateToken(loginUser);

        // 5. 缓存 Token 到 Redis（用于登出校验和在线管理），TTL = 24h
        String tokenKey = "token:user:" + user.getId();
        redisService.set(tokenKey, token, 24, TimeUnit.HOURS);

        return token;
    }

    /**
     * 登出：将 Token 加入黑名单
     */
    @Override
    public void logout(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token != null && !token.isBlank()) {
            com.hydro.common.context.UserContext.LoginUser user = jwtUtils.parseToken(token);
            if (user != null) {
                // 删除用户 Token 缓存
                redisService.delete("token:user:" + user.getUserId());
                // 加入黑名单，TTL = Token 剩余有效期
                redisService.set("token:blacklist:" + token, "revoked", 24, TimeUnit.HOURS);
            }
        }
    }

    /**
     * 记录登录失败次数，超过阈值则锁定
     */
    private void recordFailedAttempt(String username) {
        String failKey = "login:fail:" + username;
        Long count = redisService.incrementWithExpire(failKey, LOCKOUT_SECONDS);
        log.warn("Login failed for user: {}, attempts: {}", username, count);

        if (count != null && count >= MAX_LOGIN_ATTEMPTS) {
            // 锁定账号
            String lockKey = "login:lock:" + username;
            redisService.set(lockKey, "locked", LOCKOUT_SECONDS, TimeUnit.SECONDS);
            redisService.delete(failKey);
            throw new RuntimeException("密码错误次数过多，账号已被锁定，请 5 分钟后重试");
        }
    }

    /**
     * 根据用户 roleId 查询角色编码
     */
    private String resolveRoleCode(Long roleId, Long userId) {
        if (roleId != null) {
            SysRole role = sysRoleService.getById(roleId);
            if (role != null) {
                return role.getRoleCode();
            }
        }
        // 兜底：查询用户的所有角色，取第一个
        List<SysRole> roles = sysRoleService.getByUserId(userId);
        if (!roles.isEmpty()) {
            return roles.get(0).getRoleCode();
        }
        return "ENTERPRISE_ADMIN";
    }

    /**
     * 根据租户ID查询企业类型
     */
    private String resolveEnterpriseType(Long tenantId) {
        if (tenantId != null) {
            SysTenant tenant = sysTenantMapper.selectById(tenantId);
            if (tenant != null) {
                return tenant.getEnterpriseType();
            }
        }
        return "INTEGRATED";
    }
}
