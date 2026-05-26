package com.hydro.iot.service;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Netty Channel 注册中心
 * 维护设备终端手机号 -> Netty Channel 的映射，用于平台向设备下发指令
 */
@Component
public class ChannelRegistry {

    private static final Logger log = LoggerFactory.getLogger(ChannelRegistry.class);
    private static ChannelRegistry instance;

    public ChannelRegistry() {
        instance = this;
    }

    /**
     * 静态方法供非 Spring 管理的 Netty Handler 访问
     */
    public static ChannelRegistry getInstance() {
        return instance;
    }

    /** terminalPhone -> Channel */
    private final Map<String, Channel> channels = new ConcurrentHashMap<>();

    /**
     * 注册设备连接
     */
    public void register(String terminalPhone, Channel channel) {
        channels.put(terminalPhone, channel);
        log.info("【ChannelRegistry】 设备 {} 已注册, 当前在线设备数: {}", terminalPhone, channels.size());
    }

    /**
     * 注销设备连接
     */
    public void unregister(String terminalPhone) {
        Channel removed = channels.remove(terminalPhone);
        if (removed != null) {
            log.info("【ChannelRegistry】 设备 {} 已下线, 当前在线设备数: {}", terminalPhone, channels.size());
        }
    }

    /**
     * 根据终端手机号获取 Channel
     */
    public Channel getChannel(String terminalPhone) {
        Channel channel = channels.get(terminalPhone);
        if (channel != null && channel.isActive()) {
            return channel;
        }
        if (channel != null) {
            channels.remove(terminalPhone);
        }
        return null;
    }

    /**
     * 当前在线设备数
     */
    public int onlineCount() {
        // 清理失效连接后返回
        channels.entrySet().removeIf(e -> !e.getValue().isActive());
        return channels.size();
    }

    /**
     * 通过 Netty Channel 向设备发送 JT808 指令
     *
     * @param terminalPhone 终端手机号（12位BCD）
     * @param commandType   指令类型（如 LOCATION_QUERY=0x8201, TEXT_MSG=0x8300）
     * @param payload       指令载荷（纯文本或二进制内容）
     * @return 是否发送成功
     */
    public boolean dispatchCommand(String terminalPhone, int commandType, byte[] payload) {
        Channel channel = getChannel(terminalPhone);
        if (channel == null) {
            log.warn("【指令下发】 设备 {} 不在线", terminalPhone);
            return false;
        }
        try {
            // 构建 JT808 指令帧: [7E][消息头][消息体][XOR][7E]
            ByteBuf buf = Unpooled.buffer();
            try {
                // 消息头
                buf.writeShort(commandType);              // 消息ID
                int bodyLen = (payload != null) ? payload.length : 0;
                buf.writeShort(bodyLen);                  // 消息体属性(长度)
                buf.writeBytes(decodePhoneToBCD(terminalPhone)); // 终端手机号 BCD
                buf.writeShort(1);                        // 流水号

                // 消息体
                if (payload != null && payload.length > 0) {
                    buf.writeBytes(payload);
                }

                // XOR 校验
                byte xor = 0;
                byte[] headerBody = new byte[buf.readableBytes()];
                buf.getBytes(0, headerBody);
                for (byte b : headerBody) xor ^= b;

                // 组帧 (含 7E 起止符 + 转义，XOR 校验字节也参与转义)
                buf.writeByte(xor);
                ByteBuf frame = Unpooled.buffer();
                frame.writeByte(0x7E);
                while (buf.isReadable()) {
                    byte b = buf.readByte();
                    if (b == 0x7E) { frame.writeByte(0x7D); frame.writeByte(0x02); }
                    else if (b == 0x7D) { frame.writeByte(0x7D); frame.writeByte(0x01); }
                    else { frame.writeByte(b); }
                }
                frame.writeByte(0x7E);

                channel.writeAndFlush(frame).sync();
                log.info("【指令下发】 成功向设备 {} 发送指令 0x{:04X}", terminalPhone, commandType);
                return true;
            } finally {
                buf.release();
            }
        } catch (Exception e) {
            log.error("【指令下发】 向设备 {} 发送指令失败: {}", terminalPhone, e.getMessage());
            return false;
        }
    }

    /**
     * 将手机号字符串转为 BCD 编码 (6 bytes)
     */
    private byte[] decodePhoneToBCD(String phone) {
        byte[] bcd = new byte[6];
        String padded = phone != null ? phone : "000000000000";
        for (int i = 0; i < 6 && i < padded.length() / 2; i++) {
            int hi = Character.digit(padded.charAt(i * 2), 10);
            int lo = Character.digit(padded.charAt(i * 2 + 1), 10);
            bcd[i] = (byte) ((hi << 4) | lo);
        }
        return bcd;
    }
}
