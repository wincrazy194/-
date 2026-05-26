package com.hydro.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.auth.entity.SysRole;
import java.util.List;

public interface SysRoleService extends IService<SysRole> {
    /**
     * 根据角色编码查询角色
     */
    SysRole getByRoleCode(String roleCode);

    /**
     * 查询用户的所有角色
     */
    List<SysRole> getByUserId(Long userId);

    /**
     * 查询系统预置角色列表 (tenant_id=0)
     */
    List<SysRole> listSystemRoles();

    /**
     * 为用户分配角色
     */
    void assignRole(Long userId, Long roleId);

    /**
     * 移除用户角色
     */
    void removeRole(Long userId, Long roleId);
}
