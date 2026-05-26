package com.hydro.iot.handler;

import com.hydro.iot.event.IotEventPublisher;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeviceDataHandler extends SimpleChannelInboundHandler<String> {
    private static final Logger log = LoggerFactory.getLogger(DeviceDataHandler.class);

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) throws Exception {
        log.info("Received IoT Device Message: {}", msg);
        // 通过 Spring 事件总线转发至 WebSocket 推送
        IotEventPublisher.publishSensorData(msg);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("IoT TCP connection error", cause);
        ctx.close();
    }
}
