package com.hydro.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.auth.entity.SysRole;
import com.hydro.auth.entity.SysUserRole;
import com.hydro.auth.mapper.SysRoleMapper;
import com.hydro.auth.mapper.SysUserRoleMapper;
import com.hydro.auth.service.SysRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Override
    public SysRole getByRoleCode(String roleCode) {
        QueryWrapper<SysRole> wrapper = new QueryWrapper<>();
        wrapper.eq("role_code", roleCode);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public List<SysRole> getByUserId(Long userId) {
        QueryWrapper<SysUserRole> urWrapper = new QueryWrapper<>();
        urWrapper.eq("user_id", userId);
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(urWrapper);
        if (userRoles.isEmpty()) {
            return List.of();
        }
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        return baseMapper.selectBatchIds(roleIds);
    }

    @Override
    public List<SysRole> listSystemRoles() {
        QueryWrapper<SysRole> wrapper = new QueryWrapper<>();
        wrapper.eq("tenant_id", 0).eq("status", 1);
        return baseMapper.selectList(wrapper);
    }

    @Override
    @Transactional
    public void assignRole(Long userId, Long roleId) {
        QueryWrapper<SysUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("role_id", roleId);
        if (sysUserRoleMapper.selectCount(wrapper) > 0) {
            return;
        }
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        sysUserRoleMapper.insert(userRole);
    }

    @Override
    @Transactional
    public void removeRole(Long userId, Long roleId) {
        QueryWrapper<SysUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId).eq("role_id", roleId);
        sysUserRoleMapper.delete(wrapper);
    }
}
