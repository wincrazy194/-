package com.hydro.common.notification;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 通知记录实体 (MySQL 审计日志)
 */
@TableName("biz_notification_record")
public class NotificationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 通知标题 */
    private String title;

    /** 通知内容 */
    private String content;

    /** 渠道: SMS / APP_PUSH / IN_APP / EMAIL */
    private String channel;

    /** 消息类型: ORDER / ALARM / SYSTEM / DEMAND / CERTIFICATE */
    private String msgType;

    /** 接收人标识 (手机号/用户ID) */
    private String target;

    /** 状态: 0-待发送, 1-成功, 2-失败 */
    private Integer status;

    /** 是否已读: 0-未读, 1-已读 */
    private Integer isRead;

    /** 错误信息 */
    private String errorMsg;

    /** 扩展数据 (JSON) */
    private String extraJson;

    /** 创建时间 */
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getMsgType() { return msgType; }
    public void setMsgType(String msgType) { this.msgType = msgType; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getIsRead() { return isRead; }
    public void setIsRead(Integer isRead) { this.isRead = isRead; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public String getExtraJson() { return extraJson; }
    public void setExtraJson(String extraJson) { this.extraJson = extraJson; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
