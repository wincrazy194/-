package com.hydro.common.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hydro.common.context.UserContext;
import com.hydro.common.core.Result;
import com.hydro.common.notification.mapper.NotificationRecordMapper;
import com.hydro.common.notification.mapper.NotificationPreferenceMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Objects;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知管理 REST API
 */
@Tag(name = "消息通知管理 API", description = "多渠道通知发送与历史记录查询")
@RestController
@RequestMapping("/api/notification")
public class NotificationController {

    @Autowired
    private NotificationRecordMapper recordMapper;

    @Autowired
    private NotificationPreferenceService preferenceService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private NotificationPersistListener persistListener;

    @Autowired
    private InAppNotificationProvider inAppProvider;

    @Operation(summary = "发送单渠道通知")
    @PostMapping("/send")
    public Result<Void> send(@RequestBody NotificationRequest req) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        NotificationEvent event = new NotificationEvent(
                this, req.getTitle(), req.getContent(), req.getChannel());
        event.setPhone(req.getPhone());
        event.setUserId(req.getUserId());
        event.setMsgType(req.getMsgType());
        event.setExtraJson(req.getExtraJson());
        eventPublisher.publishEvent(event);
        return Result.success(null);
    }

    @Operation(summary = "发送紧急告警通知 (SMS + App Push + 站内消息)")
    @PostMapping("/emergency")
    public Result<Void> emergency(@RequestBody EmergencyAlertRequest req) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 仅管理员可发送紧急告警
        if (!"ADMIN".equals(user.getRoleCode()) && !"MANAGER".equals(user.getRoleCode())) {
            return Result.error(403, "权限不足：仅管理员可发送紧急告警");
        }
        NotificationEvent smsEvent = new NotificationEvent(
                this, req.getTitle(), req.getContent(), NotificationChannel.SMS);
        smsEvent.setPhone(req.getPhone());
        eventPublisher.publishEvent(smsEvent);

        NotificationEvent pushEvent = new NotificationEvent(
                this, req.getTitle(), req.getContent(), NotificationChannel.APP_PUSH);
        pushEvent.setUserId(req.getUserId());
        eventPublisher.publishEvent(pushEvent);

        NotificationEvent inAppEvent = new NotificationEvent(
                this, req.getTitle(), req.getContent(), NotificationChannel.IN_APP);
        inAppEvent.setUserId(req.getUserId());
        eventPublisher.publishEvent(inAppEvent);
        return Result.success(null);
    }

    @Operation(summary = "查询通知历史记录（分页）")
    @GetMapping("/records")
    public Result<Page<NotificationRecord>> records(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        LambdaQueryWrapper<NotificationRecord> wrapper = new LambdaQueryWrapper<>();
        if (channel != null && !channel.isEmpty()) wrapper.eq(NotificationRecord::getChannel, channel);
        if (status != null) wrapper.eq(NotificationRecord::getStatus, status);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                .like(NotificationRecord::getTitle, keyword)
                .or().like(NotificationRecord::getContent, keyword)
                .or().like(NotificationRecord::getTarget, keyword));
        }
        wrapper.orderByDesc(NotificationRecord::getCreateTime);
        return Result.success(recordMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Operation(summary = "查询用户站内消息")
    @GetMapping("/in-app")
    public Result<List<InAppNotificationProvider.InAppMessage>> getInAppMessages(
            @RequestParam Long userId,
            @RequestParam(required = false) String type) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        // 租户隔离：仅能查看自己的消息
        if (!user.getUserId().equals(userId) && !"ADMIN".equals(user.getRoleCode())) {
            return Result.error(403, "无权查看他人消息");
        }
        List<InAppNotificationProvider.InAppMessage> messages = inAppProvider.getByUserId(userId);
        if (type != null && !type.isEmpty()) {
            messages = messages.stream()
                    .filter(m -> type.equals(m.getMsgType()))
                    .collect(Collectors.toList());
        }
        return Result.success(messages);
    }

    @Operation(summary = "标记站内消息为已读（仅可操作自己的消息，管理员除外）")
    @PostMapping("/in-app/read")
    public Result<Void> markRead(@RequestParam Long userId, @RequestParam Long messageId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!Objects.equals(userId, user.getUserId()) && !isAdminOrManager(user)) {
            return Result.error(403, "无权操作其他用户的消息");
        }
        persistListener.markMessageRead(userId, messageId);
        return Result.success(null);
    }

    @Operation(summary = "查询用户未读消息数（仅可查自己的，管理员除外）")
    @GetMapping("/in-app/unread-count")
    public Result<Integer> unreadCount(@RequestParam Long userId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!Objects.equals(userId, user.getUserId()) && !isAdminOrManager(user)) {
            return Result.error(403, "无权查询其他用户的消息");
        }
        return Result.success(persistListener.getUnreadCount(userId));
    }

    @Operation(summary = "查询用户通知偏好设置（仅可查自己的，管理员除外）")
    @GetMapping("/preference/{userId}")
    public Result<List<NotificationPreference>> getPreferences(@PathVariable Long userId) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!Objects.equals(userId, user.getUserId()) && !isAdminOrManager(user)) {
            return Result.error(403, "无权查询其他用户的偏好");
        }
        return Result.success(preferenceService.getByUserId(userId));
    }

    @Operation(summary = "更新用户单渠道通知偏好（仅可改自己的，管理员除外）")
    @PostMapping("/preference/update")
    public Result<Void> updatePreference(@RequestBody PreferenceUpdateRequest req) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        if (!Objects.equals(req.getUserId(), user.getUserId()) && !isAdminOrManager(user)) {
            return Result.error(403, "无权修改其他用户的偏好");
        }
        if (req.getChannel() == null || req.getChannel().isEmpty()) {
            return Result.error(400, "渠道不能为空");
        }
        try {
            NotificationChannel channel = NotificationChannel.valueOf(req.getChannel().toUpperCase());
            preferenceService.updatePreference(req.getUserId(), channel, req.getEnabled());
        } catch (IllegalArgumentException e) {
            return Result.error(400, "无效的通知渠道: " + req.getChannel());
        }
        return Result.success(null);
    }

    @Operation(summary = "一键设置所有渠道通知偏好（仅可改自己的，管理员除外）")
    @PostMapping("/preference/update-all")
    public Result<Void> updateAllPreferences(@RequestBody Map<String, Object> params) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        Object userIdObj = params.get("userId");
        if (userIdObj == null) return Result.error(400, "userId 不能为空");
        Long userId = ((Number) userIdObj).longValue();
        if (!Objects.equals(userId, user.getUserId()) && !isAdminOrManager(user)) {
            return Result.error(403, "无权修改其他用户的偏好");
        }
        boolean enabled = Boolean.TRUE.equals(params.get("enabled"));
        preferenceService.updateAll(userId, enabled);
        return Result.success(null);
    }

    private boolean isAdminOrManager(UserContext.LoginUser user) {
        String roleCode = user.getRoleCode();
        return "ADMIN".equals(roleCode) || "MANAGER".equals(roleCode);
    }

    @Operation(summary = "全部标记为已读")
    @PostMapping("/in-app/read-all")
    public Result<Void> readAll() {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        persistListener.markAllRead(user.getUserId());
        return Result.success(null);
    }

    @Operation(summary = "批量标记为已读")
    @PostMapping("/in-app/batch-read")
    public Result<Void> batchRead(@RequestBody Map<String, Object> params) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        @SuppressWarnings("unchecked")
        List<Number> ids = (List<Number>) params.get("messageIds");
        if (ids == null || ids.isEmpty()) return Result.error(400, "消息 ID 列表不能为空");
        List<Long> messageIds = ids.stream().map(Number::longValue).collect(Collectors.toList());
        persistListener.markMessagesRead(user.getUserId(), messageIds);
        return Result.success(null);
    }

    @Operation(summary = "删除站内消息")
    @DeleteMapping("/in-app/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        persistListener.deleteMessage(user.getUserId(), id);
        return Result.success(null);
    }

    @Operation(summary = "批量删除站内消息")
    @DeleteMapping("/in-app/batch")
    public Result<Void> batchDelete(@RequestBody Map<String, Object> params) {
        UserContext.LoginUser user = UserContext.get();
        if (user == null) return Result.error(401, "未登录");
        @SuppressWarnings("unchecked")
        List<Number> ids = (List<Number>) params.get("messageIds");
        if (ids == null || ids.isEmpty()) return Result.error(400, "消息 ID 列表不能为空");
        List<Long> messageIds = ids.stream().map(Number::longValue).collect(Collectors.toList());
        for (Long id : messageIds) {
            persistListener.deleteMessage(user.getUserId(), id);
        }
        return Result.success(null);
    }

    // ========== Request DTOs ==========

    public static class NotificationRequest {
        private String title;
        private String content;
        private NotificationChannel channel;
        private String msgType;
        private String phone;
        private Long userId;
        private String extraJson;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public NotificationChannel getChannel() { return channel; }
        public void setChannel(NotificationChannel channel) { this.channel = channel; }
        public String getMsgType() { return msgType; }
        public void setMsgType(String msgType) { this.msgType = msgType; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getExtraJson() { return extraJson; }
        public void setExtraJson(String extraJson) { this.extraJson = extraJson; }
    }

    public static class EmergencyAlertRequest {
        private String title;
        private String content;
        private String phone;
        private Long userId;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
    }

    public static class PreferenceUpdateRequest {
        private Long userId;
        private String channel;
        private boolean enabled;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        public boolean getEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }
}
