package com.hydro.market;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Bug 8: 验证 updateDraft() 方法已添加 @Transactional 注解
 */
class UpdateDraftTransactionalTest {

    @Test
    @DisplayName("updateDraft 方法应当标注 @Transactional(rollbackFor = Exception.class)")
    void updateDraftShouldHaveTransactionalAnnotation() throws Exception {
        Class<?> clazz = Class.forName("com.hydro.market.service.impl.BizDemandServiceImpl");
        Method method = clazz.getMethod("updateDraft", Class.forName("com.hydro.market.entity.BizDemand"));

        Transactional annotation = method.getAnnotation(Transactional.class);
        assertNotNull(annotation, "updateDraft 方法缺少 @Transactional 注解");

        // Verify rollbackFor is set to Exception.class
        Class<? extends Throwable>[] rollbackFor = annotation.rollbackFor();
        assertNotNull(rollbackFor, "rollbackFor 不应为 null");
        assertEquals(1, rollbackFor.length, "rollbackFor 应包含一个类");
        assertEquals(Exception.class, rollbackFor[0], "rollbackFor 应为 Exception.class");
    }
}
