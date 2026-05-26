package com.hydro.iot.protocol;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JT/T 808 消息体解析器
 *
 * 解析帧头部和常见消息体：
 * - 0x0200 位置信息上报
 * - 0x0100 终端注册
 * - 0x0002 终端心跳
 */
public class JT808ProtocolParser {

    private static final Logger log = LoggerFactory.getLogger(JT808ProtocolParser.class);

    /** 消息 ID 常量 */
    public static final int MSG_TERMINAL_REGISTER = 0x0100;
    public static final int MSG_TERMINAL_AUTH = 0x0102;
    public static final int MSG_LOCATION_REPORT = 0x0200;
    public static final int MSG_LOCATION_QUERY = 0x8201;
    public static final int MSG_PLATFORM_RESPONSE = 0x8001;
    public static final int MSG_TERMINAL_HEARTBEAT = 0x0002;

    /**
     * 将解码后的字节流解析为 JT808Message
     *
     * 帧格式（去 7E、去转义后）：
     * [消息ID 2B][消息体属性 2B][终端手机号 6B BCD][流水号 2B][消息体 N][校验码 1B]
     */
    public JT808Message parse(byte[] data) {
        JT808Message msg = new JT808Message();

        int offset = 0;

        // 消息 ID (2 bytes, big-endian)
        if (offset + 2 > data.length) return null;
        msg.setMessageId(((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF));
        offset += 2;

        // 消息体属性 (2 bytes, big-endian)
        if (offset + 2 > data.length) return null;
        msg.setMessageBodyProps(((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF));
        offset += 2;

        // 终端手机号 (6 bytes, BCD 编码)
        if (offset + 6 > data.length) return null;
        msg.setTerminalPhone(decodeBCD(data, offset, 6));
        offset += 6;

        // 流水号 (2 bytes)
        if (offset + 2 > data.length) return null;
        msg.setFlowId(((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF));
        offset += 2;

        // 消息体 + 校验码
        int bodyLength = msg.getBodyLength();
        if (bodyLength > 0 && offset + bodyLength + 1 <= data.length) {
            byte[] body = new byte[bodyLength];
            System.arraycopy(data, offset, body, 0, bodyLength);
            msg.setBody(body);
            offset += bodyLength;

            // 校验码
            if (offset < data.length) {
                msg.setChecksum(data[offset] & 0xFF);
            }
        } else if (bodyLength == 0 && offset < data.length) {
            // 无消息体，直接是校验码
            msg.setChecksum(data[offset] & 0xFF);
        }

        // XOR 校验
        msg.setChecksumValid(verifyXOR(data));

        // 按消息 ID 解析消息体
        parseBody(msg);

        return msg;
    }

    /**
     * 解析消息体
     */
    private void parseBody(JT808Message msg) {
        int messageId = msg.getMessageId();
        byte[] body = msg.getBody();

        if (body == null || body.length == 0) return;

        switch (messageId) {
            case MSG_LOCATION_REPORT:
                parseLocationReport(msg, body);
                break;
            case MSG_TERMINAL_REGISTER:
                parseTerminalRegister(msg, body);
                break;
            default:
                break;
        }
    }

    /**
     * 0x0200 位置信息上报
     *
     * 消息体结构：
     * [报警标志 4B][状态 4B][纬度 4B][经度 4B][高程 2B][速度 2B][方向 2B][时间 6B BCD][附加信息 N]
     */
    private void parseLocationReport(JT808Message msg, byte[] body) {
        int offset = 0;

        // 报警标志 (4 bytes, big-endian)
        if (offset + 4 <= body.length) {
            long alarm = ((long) (body[offset] & 0xFF) << 24)
                       | ((body[offset + 1] & 0xFF) << 16)
                       | ((body[offset + 2] & 0xFF) << 8)
                       | (body[offset + 3] & 0xFF);
            msg.setAlarmFlag(Long.toHexString(alarm));
            offset += 4;
        }

        // 状态标志 (4 bytes)
        if (offset + 4 <= body.length) {
            long status = ((long) (body[offset] & 0xFF) << 24)
                        | ((body[offset + 1] & 0xFF) << 16)
                        | ((body[offset + 2] & 0xFF) << 8)
                        | (body[offset + 3] & 0xFF);
            msg.setStatusFlag(Long.toHexString(status));
            offset += 4;
        }

        // 纬度 (4 bytes, 单位：1/1000000 度)
        if (offset + 4 <= body.length) {
            int lat = ((body[offset] & 0xFF) << 24)
                    | ((body[offset + 1] & 0xFF) << 16)
                    | ((body[offset + 2] & 0xFF) << 8)
                    | (body[offset + 3] & 0xFF);
            msg.setLatitude(lat / 1000000.0);
            offset += 4;
        }

        // 经度 (4 bytes)
        if (offset + 4 <= body.length) {
            int lng = ((body[offset] & 0xFF) << 24)
                    | ((body[offset + 1] & 0xFF) << 16)
                    | ((body[offset + 2] & 0xFF) << 8)
                    | (body[offset + 3] & 0xFF);
            msg.setLongitude(lng / 1000000.0);
            offset += 4;
        }

        // 高程 (2 bytes)
        if (offset + 2 <= body.length) {
            msg.setAltitude((short) (((body[offset] & 0xFF) << 8) | (body[offset + 1] & 0xFF)));
            offset += 2;
        }

        // 速度 (2 bytes, 0.1 km/h)
        if (offset + 2 <= body.length) {
            msg.setSpeed((short) (((body[offset] & 0xFF) << 8) | (body[offset + 1] & 0xFF)));
            offset += 2;
        }

        // 方向 (2 bytes, 0-359 度)
        if (offset + 2 <= body.length) {
            msg.setDirection((short) (((body[offset] & 0xFF) << 8) | (body[offset + 1] & 0xFF)));
            offset += 2;
        }

        // 时间 (6 bytes, BCD: yyMMddHHmmss)
        if (offset + 6 <= body.length) {
            msg.setTimestamp(decodeBCD(body, offset, 6));
        }
    }

    /**
     * 0x0100 终端注册
     * 消息体包含省/市/终端制造商/型号/IMEI等，简化为仅记录
     */
    private void parseTerminalRegister(JT808Message msg, byte[] body) {
        // 简化解析，仅记录基本信息
        log.info("终端注册消息，手机号={}, 长度={}", msg.getTerminalPhone(), body.length);
    }

    /**
     * BCD 解码（自动去除前导零）
     */
    private String decodeBCD(byte[] data, int offset, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = offset; i < offset + length && i < data.length; i++) {
            sb.append((data[i] >> 4) & 0x0F);
            sb.append(data[i] & 0x0F);
        }
        // 去除前导零（手机号常见场景）
        String result = sb.toString();
        return result.startsWith("0") && result.length() > 10 ? result.substring(1) : result;
    }

    /**
     * 验证 XOR 校验（整个消息的 XOR，结果应为 0）
     */
    private boolean verifyXOR(byte[] data) {
        byte result = 0;
        for (byte b : data) {
            result ^= b;
        }
        return result == 0;
    }
}
