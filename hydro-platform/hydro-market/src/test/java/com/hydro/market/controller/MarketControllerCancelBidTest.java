package com.hydro.market.controller;

import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.service.RedisService;
import com.hydro.market.entity.BizDemandBid;
import com.hydro.market.service.BizDemandBidService;
import com.hydro.market.service.BizDemandService;
import com.hydro.market.service.MarketMatchService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Bug 2: cancelBid 并发锁")
class MarketControllerCancelBidTest {

    @Mock private BizDemandService bizDemandService;
    @Mock private BizDemandBidService bizDemandBidService;
    @Mock private MarketMatchService marketMatchService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private RedisService redisService;

    @InjectMocks
    private MarketController controller;

    private static final Long BID_ID = 100L;
    private static final Long TENANT_ID = 1L;

    private UserContext.LoginUser mockUser;

    @BeforeEach
    void setUp() {
        mockUser = new UserContext.LoginUser();
        mockUser.setUserId(1L);
        mockUser.setTenantId(TENANT_ID);
        mockUser.setUsername("testUser");
    }

    @Test
    @DisplayName("获取到锁时正常取消报价")
    void cancelBidWithLockAcquired() {
        BizDemandBid bid = new BizDemandBid();
        bid.setId(BID_ID);
        bid.setStatus(0);
        bid.setBidderTenantId(TENANT_ID);

        when(bizDemandBidService.getById(BID_ID)).thenReturn(bid);
        when(bizDemandBidService.updateById(any(BizDemandBid.class))).thenReturn(true);
        when(redisService.setIfAbsentRaw(contains("bid:cancel:" + BID_ID), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        when(redisService.executeLua(anyString(), anyList(), anyList())).thenReturn("1");

        try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
            userContext.when(UserContext::get).thenReturn(mockUser);

            Result<Boolean> result = controller.cancelBid(BID_ID);

            assertEquals(200, result.getCode());
            assertTrue(result.getData());
            assertEquals(2, bid.getStatus());
        }

        // Verify lock was acquired and released
        verify(redisService).setIfAbsentRaw(contains("bid:cancel:" + BID_ID), anyString(), eq(10L), eq(TimeUnit.SECONDS));
        verify(redisService).executeLua(anyString(), anyList(), anyList());
    }

    @Test
    @DisplayName("锁已被占用时返回 429")
    void cancelBidWhenLockHeld() {
        when(redisService.setIfAbsentRaw(contains("bid:cancel:" + BID_ID), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(false);

        try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
            userContext.when(UserContext::get).thenReturn(mockUser);

            Result<Boolean> result = controller.cancelBid(BID_ID);

            assertEquals(429, result.getCode());
        }

        // Verify bid was never queried (lock prevented execution)
        verify(bizDemandBidService, never()).getById(anyLong());
    }

    @Test
    @DisplayName("redisService 为 null 时降级无锁执行")
    void cancelBidRedisNullDegradation() throws Exception {
        // Use reflection to set redisService to null
        java.lang.reflect.Field field = MarketController.class.getDeclaredField("redisService");
        field.setAccessible(true);
        field.set(controller, null);

        BizDemandBid bid = new BizDemandBid();
        bid.setId(BID_ID);
        bid.setStatus(0);
        bid.setBidderTenantId(TENANT_ID);

        when(bizDemandBidService.getById(BID_ID)).thenReturn(bid);
        when(bizDemandBidService.updateById(any(BizDemandBid.class))).thenReturn(true);

        try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
            userContext.when(UserContext::get).thenReturn(mockUser);

            Result<Boolean> result = controller.cancelBid(BID_ID);

            assertEquals(200, result.getCode());
            assertTrue(result.getData());
        }
    }

    @Test
    @DisplayName("并发取消时只有一个成功获取锁")
    void onlyOneCancelSucceedsUnderConcurrency() throws Exception {
        BizDemandBid bid = new BizDemandBid();
        bid.setId(BID_ID);
        bid.setStatus(0);
        bid.setBidderTenantId(TENANT_ID);

        when(bizDemandBidService.getById(BID_ID)).thenReturn(bid);
        when(bizDemandBidService.updateById(any(BizDemandBid.class))).thenReturn(true);

        // First call returns true (lock acquired), subsequent calls return false (lock held)
        when(redisService.setIfAbsentRaw(contains("bid:cancel:" + BID_ID), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true, false, false, false, false);
        when(redisService.executeLua(anyString(), anyList(), anyList())).thenReturn("1");

        int threads = 2;
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger lockFailCount = new AtomicInteger(0);

        Runnable task = () -> {
            try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
                userContext.when(UserContext::get).thenReturn(mockUser);
                Result<Boolean> result = controller.cancelBid(BID_ID);
                if (result.getCode() == 200) {
                    successCount.incrementAndGet();
                } else if (result.getCode() == 429) {
                    lockFailCount.incrementAndGet();
                }
            } finally {
                latch.countDown();
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        latch.await(5, TimeUnit.SECONDS);

        // With lock: exactly one thread should succeed, the other gets 429
        assertEquals(1, successCount.get(), "Exactly one thread should succeed in cancelling");
        assertEquals(1, lockFailCount.get(), "One thread should fail due to lock contention");
    }

    @Test
    @DisplayName("报价状态非0时即使获取到锁也应返回错误")
    void cancelBidNonZeroStatusEvenWithLock() {
        BizDemandBid bid = new BizDemandBid();
        bid.setId(BID_ID);
        bid.setStatus(1); // Already accepted
        bid.setBidderTenantId(TENANT_ID);

        when(bizDemandBidService.getById(BID_ID)).thenReturn(bid);
        when(redisService.setIfAbsentRaw(contains("bid:cancel:" + BID_ID), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        when(redisService.executeLua(anyString(), anyList(), anyList())).thenReturn("1");

        try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
            userContext.when(UserContext::get).thenReturn(mockUser);

            Result<Boolean> result = controller.cancelBid(BID_ID);

            assertEquals(400, result.getCode());
        }

        // Lock should still be released even on business error
        verify(redisService).executeLua(anyString(), anyList(), anyList());
    }

    @Test
    @DisplayName("锁 key 格式正确")
    void lockKeyFormatIsCorrect() {
        BizDemandBid bid = new BizDemandBid();
        bid.setId(BID_ID);
        bid.setStatus(0);
        bid.setBidderTenantId(TENANT_ID);

        when(bizDemandBidService.getById(BID_ID)).thenReturn(bid);
        when(bizDemandBidService.updateById(any(BizDemandBid.class))).thenReturn(true);
        when(redisService.setIfAbsentRaw(anyString(), anyString(), eq(10L), eq(TimeUnit.SECONDS)))
                .thenReturn(true);
        when(redisService.executeLua(anyString(), anyList(), anyList())).thenReturn("1");

        try (MockedStatic<UserContext> userContext = mockStatic(UserContext.class)) {
            userContext.when(UserContext::get).thenReturn(mockUser);

            controller.cancelBid(BID_ID);
        }

        // Verify the lock key contains the correct prefix and bid ID
        verify(redisService).setIfAbsentRaw(eq("lock:bid:cancel:100"), anyString(), eq(10L), eq(TimeUnit.SECONDS));
    }
}
