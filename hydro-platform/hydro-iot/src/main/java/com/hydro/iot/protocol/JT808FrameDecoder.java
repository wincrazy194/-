package com.hydro.iot.protocol;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * JT/T 808 帧解码器 (Netty ByteToMessageDecoder)
 *
 * 职责：
 * 1. 查找 7E 起止符
 * 2. 转义还原：7D 02 → 7E, 7D 01 → 7D
 * 3. XOR 校验
 * 4. 输出解码后的完整帧字节（去首尾 7E，去转义，含 XOR 校验字节）
 */
public class JT808FrameDecoder extends ByteToMessageDecoder {

    private static final Logger log = LoggerFactory.getLogger(JT808FrameDecoder.class);

    private static final byte FLAG = 0x7E;
    private static final byte ESCAPE = 0x7D;
    private static final byte ESCAPE_7E = 0x02;
    private static final byte ESCAPE_7D = 0x01;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        if (!in.isReadable()) return;

        // 找到起始 7E
        int startIndex = in.readerIndex();
        while (in.isReadable() && in.readByte() != FLAG) {
            // 跳过非 7E 字节
        }
        if (!in.isReadable()) return;

        startIndex = in.readerIndex();

        // 查找结束 7E，同时做转义还原
        ByteBuf frame = ctx.alloc().buffer();
        try {
            boolean foundEnd = false;
            while (in.isReadable()) {
                byte b = in.readByte();
                if (b == FLAG) {
                    foundEnd = true;
                    break;
                } else if (b == ESCAPE) {
                    if (in.isReadable()) {
                        byte next = in.readByte();
                        if (next == ESCAPE_7E) {
                            frame.writeByte(FLAG);
                        } else if (next == ESCAPE_7D) {
                            frame.writeByte(ESCAPE);
                        } else {
                            // 非法转义，跳过
                            log.warn("非法转义字节: 7D {:02X}", next);
                        }
                    }
                } else {
                    frame.writeByte(b);
                }
            }

            if (foundEnd && frame.readableBytes() >= 5) {
                // 最小帧：消息ID(2B) + 消息体属性(2B) + 校验码(1B)
                // 验证 XOR 校验
                byte[] data = new byte[frame.readableBytes()];
                frame.getBytes(0, data);

                byte expectedXor = data[0];
                for (int i = 1; i < data.length; i++) {
                    expectedXor ^= data[i];
                }

                // 最后一个字节是校验码
                byte actualChecksum = data[data.length - 1];
                boolean valid = (expectedXor == 0);

                // 输出校验前的完整数据（包含校验字节，不含 7E）
                ByteBuf result = ctx.alloc().buffer(data.length);
                result.writeBytes(data);
                out.add(result);

                log.debug("JT808 帧解码，长度={}，XOR校验={}", data.length, valid ? "通过" : "失败");
            } else if (foundEnd) {
                log.warn("JT808 帧太短: {} bytes", frame.readableBytes());
            } else {
                // 未找到结束符，等待更多数据
                in.readerIndex(startIndex - 1); // 回退到起始 7E
            }
        } finally {
            frame.release();
        }
    }
}
