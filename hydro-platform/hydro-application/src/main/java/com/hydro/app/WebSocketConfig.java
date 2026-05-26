package com.hydro.app;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置
 * 替代 SSE，提供更高效的双向实时通信
 *
 * 端点:
 *   /ws/iot/stream  — IoT 传感器实时数据流
 *   /ws/iot/alert   — BOG 风险告警推送
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebSocketIotHandler webSocketIotHandler;

    public WebSocketConfig(WebSocketIotHandler webSocketIotHandler) {
        this.webSocketIotHandler = webSocketIotHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // IoT 实时数据流
        registry.addHandler(webSocketIotHandler, "/ws/iot/stream")
                .setAllowedOrigins("*");
        // BOG 风险告警推送
        registry.addHandler(webSocketIotHandler, "/ws/iot/alert")
                .setAllowedOrigins("*");
    }
}
