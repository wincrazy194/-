package com.hydro.auth.service;

import com.hydro.auth.entity.SysUser;
import com.hydro.auth.mapper.SysUserMapper;
import com.hydro.auth.service.impl.BizPersonCredentialServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Verifies that resetPassword() no longer uses a hardcoded password.
 * <p>
 * - When auth.reset-password is empty/unset, each call generates a unique random password.
 * - When auth.reset-password is configured, it uses that exact value.
 */
@ExtendWith(MockitoExtension.class)
class BizPersonCredentialServiceResetPasswordTest {

    @Mock
    private SysUserMapper sysUserMapper;

    @InjectMocks
    private BizPersonCredentialServiceImpl service;

    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        // Return a fresh SysUser instance each time to avoid reference aliasing
        lenient().when(sysUserMapper.selectById(USER_ID)).thenAnswer(inv -> {
            SysUser user = new SysUser();
            user.setId(USER_ID);
            user.setUsername("testuser");
            user.setPassword("oldpassword");
            return user;
        });
        lenient().when(sysUserMapper.updateById(any(SysUser.class))).thenReturn(1);
    }

    @Test
    void shouldUseConfiguredPasswordWhenSet() {
        String configuredPassword = "Test@Config123";
        ReflectionTestUtils.setField(service, "configuredResetPassword", configuredPassword);

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);

        service.resetPassword(USER_ID);

        verify(sysUserMapper).updateById(userCaptor.capture());
        String encoded = userCaptor.getValue().getPassword();

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        assertTrue(encoder.matches(configuredPassword, encoded),
                "Encoded password should match the configured password");
    }

    @Test
    void shouldGenerateDifferentRandomPasswordsWhenConfigIsEmpty() {
        // configuredResetPassword defaults to "" (no explicit config)

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);

        service.resetPassword(USER_ID);
        service.resetPassword(USER_ID);

        verify(sysUserMapper, times(2)).updateById(userCaptor.capture());

        String encoded1 = userCaptor.getAllValues().get(0).getPassword();
        String encoded2 = userCaptor.getAllValues().get(1).getPassword();

        // Two random passwords should produce different BCrypt hashes
        assertNotEquals(encoded1, encoded2,
                "Random passwords should produce different BCrypt hashes");
    }
}
