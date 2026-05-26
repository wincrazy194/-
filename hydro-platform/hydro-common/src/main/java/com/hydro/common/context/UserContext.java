package com.hydro.common.context;

public class UserContext {
    private static final ThreadLocal<LoginUser> USER_THREAD_LOCAL = new ThreadLocal<>();

    public static void set(LoginUser user) {
        USER_THREAD_LOCAL.set(user);
    }

    public static LoginUser get() {
        return USER_THREAD_LOCAL.get();
    }

    public static Long getTenantId() {
        LoginUser loginUser = get();
        return loginUser != null ? loginUser.getTenantId() : null;
    }

    public static Long getUserId() {
        LoginUser loginUser = get();
        return loginUser != null ? loginUser.getUserId() : null;
    }

    public static void remove() {
        USER_THREAD_LOCAL.remove();
    }

    public static class LoginUser {
        private Long userId;
        private Long tenantId;
        private String username;
        private String roleCode;
        private String enterpriseType;
        public LoginUser() {}
        public LoginUser(Long userId, Long tenantId, String username, String roleCode, String enterpriseType) {
            this.userId = userId;
            this.tenantId = tenantId;
            this.username = username;
            this.roleCode = roleCode;
            this.enterpriseType = enterpriseType;
        }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Long getTenantId() { return tenantId; }
        public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRoleCode() { return roleCode; }
        public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
        public String getEnterpriseType() { return enterpriseType; }
        public void setEnterpriseType(String enterpriseType) { this.enterpriseType = enterpriseType; }
    }
}
