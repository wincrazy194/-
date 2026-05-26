package com.hydro.common.utils;

import com.hydro.common.context.UserContext;

import java.util.Objects;

/**
 * 多租户归属校验工具类
 * 供 Service 层方法在直接 getById() 后快速校验实体是否属于当前租户
 */
public class TenantValidator {

    /**
     * 校验实体属于当前租户，否则抛 RuntimeException
     * @param entityTenantId 实体的租户ID
     * @param entityType 实体类型描述（用于异常消息）
     */
    public static void verify(Long entityTenantId, String entityType) {
        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId == null) {
            throw new RuntimeException("未登录");
        }
        if (!Objects.equals(entityTenantId, currentTenantId)) {
            throw new RuntimeException("无权访问其他企业的数据: " + entityType);
        }
    }

    /**
     * 返回实体是否属于当前租户
     */
    public static boolean isOwner(Long entityTenantId) {
        return Objects.equals(UserContext.getTenantId(), entityTenantId);
    }

    /**
     * 检查当前用户是否为平台管理员（PLATFORM 企业类型 + ADMIN 角色）
     */
    public static boolean isPlatformAdmin() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return false;
        return "PLATFORM".equals(user.getEnterpriseType()) && "ADMIN".equals(user.getRoleCode());
    }
}
