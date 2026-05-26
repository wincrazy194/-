package com.hydro.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hydro.auth.entity.SysRole;
import com.hydro.auth.entity.SysTenant;
import com.hydro.auth.entity.SysUser;
import com.hydro.auth.mapper.SysTenantMapper;
import com.hydro.auth.mapper.SysUserMapper;
import com.hydro.auth.service.SysRoleService;
import com.hydro.auth.service.SysUserService;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.service.RedisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "登录与认证接口")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private SysUserService sysUserService;
    @Autowired
    private SysUserMapper sysUserMapper;
    @Autowired
    private SysTenantMapper sysTenantMapper;
    @Autowired
    private SysRoleService sysRoleService;
    @Autowired(required = false)
    private RedisService redisService;

    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Operation(summary = "后台门户及前端APP调用登录获取Token")
    @PostMapping("/login")
    public Result<String> login(@RequestParam String username, @RequestParam String password) {
        try {
            String token = sysUserService.login(username, password);
            return Result.success(token);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "用户名或密码错误";
            if (msg.contains("锁定") || msg.contains("太多")) {
                return Result.error(429, msg);
            }
            // 统一错误消息，防止用户名枚举
            return Result.error(401, "用户名或密码错误");
        }
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && !token.isEmpty()) {
            sysUserService.logout(token);
        }
        return Result.success(null);
    }

    @Operation(summary = "登录态修改密码（验证旧密码 + 短信验证码）")
    @PutMapping("/change-password")
    public Result<Void> changePassword(@RequestParam String oldPassword,
                                       @RequestParam String newPassword,
                                       @RequestParam(required = false) String code) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        SysUser sysUser = sysUserMapper.selectById(user.getUserId());
        if (sysUser == null) return Result.error(404, "用户不存在");
        if (!encoder.matches(oldPassword, sysUser.getPassword())) {
            return Result.error(400, "旧密码不正确");
        }
        if (newPassword.length() < 6) {
            return Result.error(400, "新密码至少6位");
        }
        // 验证短信验证码（若已提供，则必须校验通过）
        if (code != null && !code.isEmpty()) {
            if (redisService == null) {
                return Result.error(500, "验证码服务不可用，请稍后重试");
            }
            Object storedObj = redisService.get("reset:code:" + sysUser.getUsername());
            String stored = storedObj != null ? String.valueOf(storedObj) : null;
            if (stored == null || !stored.equals(code)) {
                return Result.error(400, "验证码错误或已过期");
            }
            redisService.delete("reset:code:" + sysUser.getUsername());
        }
        sysUser.setPassword(encoder.encode(newPassword));
        sysUser.setUpdateTime(java.time.LocalDateTime.now());
        sysUserMapper.updateById(sysUser);
        return Result.success(null);
    }

    @Operation(summary = "发送短信验证码（忘记密码/绑定手机）")
    @PostMapping("/forgot-password/send-code")
    public Result<String> sendResetCode(@RequestParam String username,
                                         @RequestParam String phone,
                                         @RequestParam(required = false, defaultValue = "reset") String mode) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) return Result.error(404, "账号不存在");
        if (!"bind".equals(mode)) {
            if (user.getPhone() == null || !user.getPhone().equals(phone)) {
                return Result.error(400, "手机号与注册手机号不一致");
            }
        }
        // 频率限制：同一用户 60 秒内仅可发送一次
        String rateKey = "rate:send-code:" + username;
        if (redisService != null && redisService.get(rateKey) != null) {
            return Result.error(429, "验证码已发送，请 60 秒后重试");
        }
        String code = String.valueOf((int)(Math.random() * 900000) + 100000);
        if (redisService != null) {
            redisService.set("reset:code:" + username, code, 5, java.util.concurrent.TimeUnit.MINUTES);
            redisService.set(rateKey, "1", 60, java.util.concurrent.TimeUnit.SECONDS);
        }
        // 模拟发送: 控制台输出验证码
        String label = "bind".equals(mode) ? "绑定手机" : "忘记密码";
        System.err.println("");
        System.err.println("╔══════════════════════════════════════════════╗");
        System.err.println("║  📱 验证码 [" + label + "]                          ║");
        System.err.println("║  账号: " + String.format("%-20s", username) + " 验证码: " + String.format("%-6s", code) + "      ║");
        System.err.println("║  有效期: 5 分钟                                    ║");
        System.err.println("╚══════════════════════════════════════════════╝");
        System.err.println("");
        String tail = phone.length() >= 4 ? phone.substring(phone.length() - 4) : phone;
        return Result.success("验证码已发送至尾号" + tail + "的手机");
    }

    @Operation(summary = "忘记密码 — 验证码校验并重置密码")
    @PostMapping("/forgot-password/reset")
    public Result<Void> resetPassword(@RequestParam String username,
                                       @RequestParam String code,
                                       @RequestParam String newPassword) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) return Result.error(404, "账号不存在");
        if (redisService == null) {
            return Result.error(500, "验证码服务不可用，请稍后重试");
        }
        Object storedObj = redisService.get("reset:code:" + username);
        String stored = storedObj != null ? String.valueOf(storedObj) : null;
        if (stored == null || !stored.equals(code)) {
            return Result.error(400, "验证码错误或已过期");
        }
        redisService.delete("reset:code:" + username);
        user.setPassword(encoder.encode(newPassword));
        user.setUpdateTime(java.time.LocalDateTime.now());
        sysUserMapper.updateById(user);
        return Result.success(null);
    }

    @Operation(summary = "企业入驻申请（创建租户 + 管理员账号，待审核）")
    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, Object> req) {
        String companyName = (String) req.get("companyName");
        String creditCode = (String) req.get("creditCode");
        String enterpriseType = (String) req.get("enterpriseType");
        String contactName = (String) req.get("contactName");
        String contactPhone = (String) req.get("contactPhone");
        String username = (String) req.get("username");
        String password = (String) req.get("password");

        if (companyName == null || creditCode == null || contactName == null
                || contactPhone == null || username == null || password == null) {
            return Result.error(400, "企业名称/信用代码/联系人/手机/账号/密码不能为空");
        }
        // 检查用户名是否已存在
        SysUser existing = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (existing != null) return Result.error(400, "该账号已被注册");

        // 创建租户（待审核）
        SysTenant tenant = new SysTenant();
        tenant.setName(companyName);
        tenant.setCreditCode(creditCode);
        tenant.setEnterpriseType(enterpriseType != null ? enterpriseType : "TRANSPORT_PROVIDER");
        tenant.setContactName(contactName);
        tenant.setContactPhone(contactPhone);
        tenant.setStatus(1);
        tenant.setAuditStatus(0); // 待审核
        tenant.setCreateTime(java.time.LocalDateTime.now());
        tenant.setUpdateTime(java.time.LocalDateTime.now());
        sysTenantMapper.insert(tenant);

        // 创建管理员用户
        SysUser user = new SysUser();
        user.setTenantId(tenant.getId());
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setRealName(contactName);
        user.setPhone(contactPhone);
        user.setStatus(1);
        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());
        // 查找第一个 ADMIN 角色（可能每个租户都有一条）
        List<SysRole> adminRoles = sysRoleService.list(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "ADMIN").last("LIMIT 1"));
        SysRole adminRole = adminRoles.isEmpty() ? null : adminRoles.get(0);
        if (adminRole != null) user.setRoleId(adminRole.getId());
        sysUserMapper.insert(user);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("tenantId", tenant.getId());
        result.put("userId", user.getId());
        result.put("message", "入驻申请已提交，请等待平台运营官审核");
        return Result.success(result);
    }
}
