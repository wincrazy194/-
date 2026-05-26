package com.hydro.auth;

import com.hydro.auth.service.impl.BizPersonCredentialServiceImpl;
import com.hydro.auth.service.impl.BizTenantQualificationServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证 refreshAllExpiryStatus 方法上存在 @Transactional 注解，
 * 防止批量刷新中途失败导致状态不一致。
 */
class RefreshAllExpiryStatusTransactionTest {

    @Test
    @DisplayName("BizPersonCredentialServiceImpl.refreshAllExpiryStatus 应标注 @Transactional")
    void personCredentialRefreshAllExpiryStatusShouldBeTransactional() throws NoSuchMethodException {
        Method method = BizPersonCredentialServiceImpl.class
                .getMethod("refreshAllExpiryStatus");
        Transactional annotation = method.getAnnotation(Transactional.class);

        assertNotNull(annotation,
                "refreshAllExpiryStatus 缺少 @Transactional 注解");
        assertTrue(annotation.rollbackFor().length > 0,
                "@Transactional 应包含 rollbackFor 配置");

        boolean hasExceptionClass = false;
        for (Class<?> clz : annotation.rollbackFor()) {
            if (clz == Exception.class) {
                hasExceptionClass = true;
                break;
            }
        }
        assertTrue(hasExceptionClass,
                "@Transactional 应配置 rollbackFor = Exception.class");
    }

    @Test
    @DisplayName("BizTenantQualificationServiceImpl.refreshAllExpiryStatus 应标注 @Transactional")
    void tenantQualificationRefreshAllExpiryStatusShouldBeTransactional() throws NoSuchMethodException {
        Method method = BizTenantQualificationServiceImpl.class
                .getMethod("refreshAllExpiryStatus");
        Transactional annotation = method.getAnnotation(Transactional.class);

        assertNotNull(annotation,
                "refreshAllExpiryStatus 缺少 @Transactional 注解");
        assertTrue(annotation.rollbackFor().length > 0,
                "@Transactional 应包含 rollbackFor 配置");

        boolean hasExceptionClass = false;
        for (Class<?> clz : annotation.rollbackFor()) {
            if (clz == Exception.class) {
                hasExceptionClass = true;
                break;
            }
        }
        assertTrue(hasExceptionClass,
                "@Transactional 应配置 rollbackFor = Exception.class");
    }
}
