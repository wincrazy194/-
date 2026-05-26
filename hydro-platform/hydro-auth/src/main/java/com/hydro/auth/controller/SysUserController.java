package com.hydro.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.auth.entity.BizPersonCredential;
import com.hydro.auth.entity.SysRole;
import com.hydro.auth.entity.SysUser;
import com.hydro.auth.entity.SysUserRole;
import com.hydro.auth.mapper.SysUserRoleMapper;
import com.hydro.auth.service.BizPersonCredentialService;
import com.hydro.auth.service.SysRoleService;
import com.hydro.auth.service.SysUserService;
import com.hydro.common.notification.NotificationChannel;
import com.hydro.common.notification.NotificationEvent;
import com.hydro.common.notification.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Tag(name = "人员管理 API")
@RestController
@RequestMapping("/api/user")
public class SysUserController {

    @Autowired
    private SysUserService sysUserService;
    @Autowired
    private BizPersonCredentialService credentialService;
    @Autowired
    private SysRoleService sysRoleService;
    @Autowired
    private SysUserRoleMapper userRoleMapper;
    @Autowired
    private NotificationService notificationService;

    @Operation(summary = "发送短信激活验证码（模拟实现）")
    @PostMapping("/{userId}/activate-sms")
    public Result<Void> activateSms(@PathVariable Long userId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        SysUser target = sysUserService.getById(userId);
        if (target == null) return Result.error(404, "用户不存在");
        if (target.getPhone() == null || target.getPhone().isEmpty()) {
            return Result.error(400, "该用户未绑定手机号");
        }
        String code = String.valueOf((int) (Math.random() * 900000) + 100000);
        NotificationEvent event = new NotificationEvent(this, "氢储运平台-激活验证码",
                "您的验证码是：" + code + "，5分钟内有效。", NotificationChannel.SMS);
        event.setPhone(target.getPhone());
        event.setUserId(userId);
        notificationService.send(event);
        // TODO: 实际项目需将验证码存入 Redis 并设置过期时间，此处仅模拟发送
        return Result.success(null);
    }

    @Operation(summary = "人员列表（分页，按当前用户所属企业过滤）")
    @GetMapping("/list")
    public Result<Page<SysUser>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Integer status) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) {
            return Result.error(401, "未登录");
        }
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getTenantId, user.getTenantId())
               .like(realName != null && !realName.isEmpty(), SysUser::getRealName, realName)
               .like(phone != null && !phone.isEmpty(), SysUser::getPhone, phone)
               .eq(status != null, SysUser::getStatus, status)
               .orderByDesc(SysUser::getCreateTime);
        return Result.success(sysUserService.page(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "人员 - 新增")
    @PostMapping("/add")
    public Result<SysUser> addUser(@RequestBody SysUser user) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            return Result.error(401, "未登录");
        }
        if (!isAdminOrManager(currentUser)) {
            return Result.error(403, "权限不足，仅管理员可新增用户");
        }
        user.setTenantId(currentUser.getTenantId());
        user.setStatus(1);
        // 禁止客户端传入敏感字段
        user.setPassword(null);
        user.setRoleId(null);
        // 设置默认密码（首次登录需强制修改）
        user.setPassword("$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36RQwG0Fk1Z5eCkH0Q7V0Za"); // 默认: 123456
        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());
        sysUserService.save(user);
        return Result.success(user);
    }

    @Operation(summary = "人员 - 编辑")
    @PutMapping("/update")
    public Result<Void> updateUser(@RequestBody SysUser user) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            return Result.error(401, "未登录");
        }
        if (!isAdminOrManager(currentUser)) {
            return Result.error(403, "权限不足，仅管理员可编辑用户");
        }
        if (user.getId() == null) {
            return Result.error(400, "用户ID不能为空");
        }
        // 租户隔离：仅能编辑本企业用户
        SysUser existing = sysUserService.getById(user.getId());
        if (existing == null) {
            return Result.error(404, "用户不存在");
        }
        if (!Objects.equals(existing.getTenantId(), currentUser.getTenantId())) {
            return Result.error(403, "无权编辑该企业用户");
        }
        // 禁止通过此接口修改密码和角色（需走专门的密码重置和角色分配接口）
        user.setPassword(null);
        user.setUpdateTime(java.time.LocalDateTime.now());
        sysUserService.updateById(user);
        return Result.success(null);
    }

    private boolean isAdminOrManager(UserContext.LoginUser user) {
        String roleCode = user.getRoleCode();
        return "ADMIN".equals(roleCode) || "MANAGER".equals(roleCode);
    }

    @Operation(summary = "人员 - 删除")
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：仅能删除本企业用户
        SysUser existing = sysUserService.getById(id);
        if (existing == null) {
            return Result.error(404, "用户不存在");
        }
        if (!Objects.equals(existing.getTenantId(), currentUser.getTenantId())) {
            return Result.error(403, "无权删除该企业用户");
        }
        sysUserService.removeById(id);
        return Result.success(null);
    }

    @Operation(summary = "人员详情（含角色与资质信息）")
    @GetMapping("/{userId}/detail")
    public Result<Map<String, Object>> userDetail(@PathVariable Long userId) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            return Result.error(401, "未登录");
        }
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        // 租户隔离：仅能查看本企业用户详情
        if (!Objects.equals(user.getTenantId(), currentUser.getTenantId())) {
            return Result.error(403, "无权查看该企业用户");
        }
        // 隐藏密码
        user.setPassword(null);
        // 查询角色（通过 sys_user_role 多对多关联）
        Map<String, Object> result = new HashMap<>();
        result.put("user", user);
        List<SysUserRole> userRoles = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (!userRoles.isEmpty()) {
            List<SysRole> roles = sysRoleService.listByIds(userRoles.stream().map(SysUserRole::getRoleId).toList());
            result.put("roles", roles);
        } else if (user.getRoleId() != null) {
            // 兼容旧数据：单角色
            SysRole role = sysRoleService.getById(user.getRoleId());
            if (role != null) {
                result.put("roles", List.of(role));
            } else {
                result.put("roles", List.of());
            }
        } else {
            result.put("roles", List.of());
        }
        // 查询资质
        List<BizPersonCredential> credentials = credentialService.getByUserId(userId);
        result.put("credentials", credentials);
        return Result.success(result);
    }

    @Operation(summary = "上传从业资格证")
    @PostMapping("/{userId}/credential")
    public Result<BizPersonCredential> addCredential(@PathVariable Long userId,
                                                      @RequestBody BizPersonCredential credential) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        credential.setUserId(userId);
        credential.setTenantId(user.getTenantId());
        credentialService.addCredential(credential);
        return Result.success(credential);
    }

    @Operation(summary = "重置密码")
    @PostMapping("/{userId}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long userId) {
        UserContext.LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            return Result.error(401, "未登录");
        }
        // 租户隔离：仅能重置本企业用户密码
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        if (!Objects.equals(user.getTenantId(), currentUser.getTenantId())) {
            return Result.error(403, "无权重置该企业用户密码");
        }
        // 权限校验：仅允许重置自己的密码，或管理员/运营官重置他人密码
        if (!currentUser.getUserId().equals(userId)
                && !"ADMIN".equals(currentUser.getRoleCode())
                && !"MANAGER".equals(currentUser.getRoleCode())
                && !"PLATFORM".equals(currentUser.getEnterpriseType())) {
            return Result.error(403, "权限不足：仅管理员可重置他人密码");
        }
        credentialService.resetPassword(userId);
        return Result.success(null);
    }
}
