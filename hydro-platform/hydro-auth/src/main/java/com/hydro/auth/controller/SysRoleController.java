package com.hydro.auth.controller;

import com.hydro.auth.entity.SysRole;
import com.hydro.auth.entity.SysUser;
import com.hydro.auth.mapper.SysUserMapper;
import com.hydro.auth.service.SysRoleService;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@Tag(name = "角色管理接口")
@RestController
@RequestMapping("/api/auth/role")
public class SysRoleController {

    @Autowired
    private SysRoleService sysRoleService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Operation(summary = "查询系统预置角色列表")
    @GetMapping("/list")
    public Result<List<SysRole>> listSystemRoles() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        return Result.success(sysRoleService.listSystemRoles());
    }

    @Operation(summary = "查询用户的角色（仅可查同租户用户）")
    @GetMapping("/user/{userId}")
    public Result<List<SysRole>> getUserRoles(@PathVariable Long userId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        SysUser targetUser = sysUserMapper.selectById(userId);
        if (targetUser == null || !Objects.equals(targetUser.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权查看其他企业用户的角色");
        }
        return Result.success(sysRoleService.getByUserId(userId));
    }

    @Operation(summary = "为用户分配角色（仅可操作同租户用户）")
    @PostMapping("/assign")
    public Result<Void> assignRole(@RequestParam Long userId, @RequestParam Long roleId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode()) && !"MANAGER".equals(user.getRoleCode())) {
            return Result.error(403, "权限不足：仅管理员可分配角色");
        }
        SysUser targetUser = sysUserMapper.selectById(userId);
        if (targetUser == null || !Objects.equals(targetUser.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业用户的角色");
        }
        sysRoleService.assignRole(userId, roleId);
        return Result.success(null);
    }

    @Operation(summary = "移除用户角色（仅可操作同租户用户）")
    @DeleteMapping("/remove")
    public Result<Void> removeRole(@RequestParam Long userId, @RequestParam Long roleId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!"ADMIN".equals(user.getRoleCode()) && !"MANAGER".equals(user.getRoleCode())) {
            return Result.error(403, "权限不足：仅管理员可移除角色");
        }
        SysUser targetUser = sysUserMapper.selectById(userId);
        if (targetUser == null || !Objects.equals(targetUser.getTenantId(), user.getTenantId())) {
            return Result.error(403, "无权操作其他企业用户的角色");
        }
        sysRoleService.removeRole(userId, roleId);
        return Result.success(null);
    }
}
