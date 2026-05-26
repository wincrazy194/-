package com.hydro.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.hydro.common.context.UserContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 拦截器配置：分页 + 多租户自动隔离
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // 1. 分页拦截器（必须先注册）
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(500L);
        interceptor.addInnerInterceptor(pagination);

        // 2. 租户隔离拦截器
        TenantLineInnerInterceptor tenant = new TenantLineInnerInterceptor();
        tenant.setTenantLineHandler(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                Long id = UserContext.getTenantId();
                // 返回 null 时拦截器不附加任何租户条件（匿名/跨租户场景）
                return id == null ? null : new LongValue(id);
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id";
            }

            @Override
            public boolean ignoreTable(String tableName) {
                // 以下表不附加 tenant_id 过滤
                return "sys_tenant".equals(tableName)
                    || "sys_user".equals(tableName)
                    || "sys_role".equals(tableName)
                    || "sys_user_role".equals(tableName)
                    || "sys_config".equals(tableName)
                    || "biz_demand".equals(tableName)           // 市场大厅公开浏览
                    || "biz_demand_bid".equals(tableName)       // 报价跨租户查询
                    || "biz_notification_record".equals(tableName) // 通知记录（按 target 区分用户）
                    || "biz_notification_preference".equals(tableName) // 用户通知偏好
                    || "biz_order_node_log".equals(tableName);  // 订单节点日志（通过 order_id 关联，无 tenant_id）
            }
        });
        interceptor.addInnerInterceptor(tenant);

        return interceptor;
    }
}
