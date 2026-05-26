package com.hydro.iot.handler;

import com.hydro.iot.event.IotEventPublisher;
import com.hydro.iot.protocol.JT808Message;
import com.hydro.iot.protocol.JT808ProtocolParser;
import com.hydro.iot.service.ChannelRegistry;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.util.AttributeKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JT/T 808 协议消息处理器
 * 替换原有的 DeviceDataHandler（纯 String 透传）
 *
 * 处理逻辑：
 * 1. 解析 JT808Message
 * 2. 心跳 (0x0002) → 回复平台通用应答
 * 3. 位置上报 (0x0200) → 发布 GpsLocationEvent
 * 4. 终端注册 (0x0100) → 记录日志
 * 5. 连接/断开 → 注册/注销 Channel 用于指令下发
 */
public class JT808MessageHandler extends SimpleChannelInboundHandler<ByteBuf> {

    private static final Logger log = LoggerFactory.getLogger(JT808MessageHandler.class);
    private static final AttributeKey<String> ATTR_PHONE = AttributeKey.valueOf("terminalPhone");

    private final JT808ProtocolParser parser = new JT808ProtocolParser();

    /** 平台通用应答标志 */
    private static final int MSG_PLATFORM_RESPONSE = 0x8001;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ByteBuf msg) throws Exception {
        byte[] data = new byte[msg.readableBytes()];
        msg.readBytes(data);

        JT808Message jtMsg = parser.parse(data);
        if (jtMsg == null) {
            log.warn("JT808 消息解析失败，原始长度: {}", data.length);
            return;
        }

        if (!jtMsg.isChecksumValid()) {
            log.warn("JT808 XOR 校验失败，手机号: {}, 消息ID: 0x{:04X}",
                    jtMsg.getTerminalPhone(), jtMsg.getMessageId());
            return;
        }

        // 保存终端手机号到 channel 属性，并注册到 ChannelRegistry
        if (jtMsg.getTerminalPhone() != null) {
            ctx.channel().attr(ATTR_PHONE).set(jtMsg.getTerminalPhone());
            ChannelRegistry registry = ChannelRegistry.getInstance();
            if (registry != null) {
                registry.register(jtMsg.getTerminalPhone(), ctx.channel());
            }
        }

        int messageId = jtMsg.getMessageId();

        switch (messageId) {
            case JT808ProtocolParser.MSG_TERMINAL_HEARTBEAT:
                log.info("【JT808 心跳】 终端: {}", jtMsg.getTerminalPhone());
                break;

            case JT808ProtocolParser.MSG_LOCATION_REPORT:
                log.info("【JT808 位置上报】 终端: {}, 经度: {}, 纬度: {}, 速度: {}km/h, 时间: {}",
                        jtMsg.getTerminalPhone(), jtMsg.getLongitude(), jtMsg.getLatitude(),
                        jtMsg.getSpeed() / 10.0, jtMsg.getTimestamp());

                // 发布 Spring GPS 事件
                IotEventPublisher.publishGpsLocation(
                        jtMsg.getTerminalPhone(),
                        jtMsg.getLongitude(),
                        jtMsg.getLatitude(),
                        jtMsg.getAltitude(),
                        jtMsg.getSpeed(),
                        jtMsg.getDirection(),
                        jtMsg.getTimestamp(),
                        jtMsg.getAlarmFlag()
                );
                break;

            case JT808ProtocolParser.MSG_TERMINAL_REGISTER:
                log.info("【JT808 终端注册】 终端: {}", jtMsg.getTerminalPhone());
                break;

            default:
                log.info("【JT808 消息】 ID: 0x{:04X}, 终端: {}, 体长: {}",
                        messageId, jtMsg.getTerminalPhone(), jtMsg.getBodyLength());
                break;
        }

        // 回复平台通用应答（心跳和位置上报都需要应答）
        if (messageId == JT808ProtocolParser.MSG_TERMINAL_HEARTBEAT
                || messageId == JT808ProtocolParser.MSG_LOCATION_REPORT
                || messageId == JT808ProtocolParser.MSG_TERMINAL_REGISTER) {
            sendPlatformResponse(ctx, jtMsg);
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("【JT808 连接】 设备接入: {}", ctx.channel().remoteAddress());
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        String phone = ctx.channel().attr(ATTR_PHONE).get();
        log.info("【JT808 断开】 终端: {}, 地址: {}", phone, ctx.channel().remoteAddress());
        // 从 ChannelRegistry 注销
        ChannelRegistry registry = ChannelRegistry.getInstance();
        if (registry != null && phone != null) {
            registry.unregister(phone);
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("【JT808 异常】 {}", cause.getMessage(), cause);
        ctx.close();
    }

    /**
     * 发送平台通用应答 (0x8001)
     *
     * 消息体：
     * [应答流水号 2B][应答ID 2B][结果 1B: 0=成功/确认, 1=失败, 2=消息有误, 3=不支持]
     */
    private void sendPlatformResponse(ChannelHandlerContext ctx, JT808Message original) {
        ByteBuf buf = Unpooled.buffer();
        try {
            // 消息头 (不包含 7E，由编码器处理)
            buf.writeShort(MSG_PLATFORM_RESPONSE);       // 消息ID: 0x8001
            buf.writeShort(5);                            // 消息体属性: 长度=5
            buf.writeBytes(decodePhoneToBCD(original.getTerminalPhone())); // 终端手机号
            buf.writeShort(original.getFlowId());         // 流水号
            // 消息体
            buf.writeShort(original.getFlowId());         // 应答流水号
            buf.writeShort(original.getMessageId());      // 应答ID
            buf.writeByte(0);                             // 结果: 成功

            // XOR 校验
            byte xor = 0;
            byte[] allBytes = new byte[buf.readableBytes()];
            buf.getBytes(0, allBytes);
            for (byte b : allBytes) xor ^= b;
            buf.writeByte(xor);

            // 加上 7E 起止符
            ByteBuf frame = Unpooled.buffer();
            frame.writeByte(0x7E);
            // 转义处理
            while (buf.isReadable()) {
                byte b = buf.readByte();
                if (b == 0x7E) {
                    frame.writeByte(0x7D);
                    frame.writeByte(0x02);
                } else if (b == 0x7D) {
                    frame.writeByte(0x7D);
                    frame.writeByte(0x01);
                } else {
                    frame.writeByte(b);
                }
            }
            frame.writeByte(0x7E);

            ctx.writeAndFlush(frame);
        } finally {
            buf.release();
        }
    }

    /**
     * 将手机号字符串转为 BCD 编码 (6 bytes)
     * 输入如 "013800138000"，输出 6 字节 BCD
     */
    private byte[] decodePhoneToBCD(String phone) {
        byte[] bcd = new byte[6];
        String padded = phone != null ? phone : "000000000000";
        // 取前 12 位数字
        for (int i = 0; i < 6 && i < padded.length() / 2; i++) {
            int hi = Character.digit(padded.charAt(i * 2), 10);
            int lo = Character.digit(padded.charAt(i * 2 + 1), 10);
            bcd[i] = (byte) ((hi << 4) | lo);
        }
        return bcd;
    }
}
