package com.hydro.app;

import com.hydro.iot.event.BogHighRiskEvent;
import com.hydro.iot.event.GpsLocationEvent;
import com.hydro.iot.event.SensorDataEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 实时推送处理器
 *
 * 根据连接路径区分两种订阅:
 *   /ws/iot/stream — IoT 传感器数据实时流
 *   /ws/iot/alert  — BOG 高风险告警推送
 *
 * 前端连接示例:
 *   const ws = new WebSocket('ws://localhost:8080/ws/iot/stream');
 *   ws.onmessage = (e) => { const data = JSON.parse(e.data); ... };
 */
@Component
public class WebSocketIotHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(WebSocketIotHandler.class);

    /** 订阅 IoT 数据流的 session 集合 */
    private final Map<String, WebSocketSession> streamSessions = new ConcurrentHashMap<>();
    /** 订阅 BOG 告警的 session 集合 */
    private final Map<String, WebSocketSession> alertSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String path = session.getUri().getPath();
        String id = session.getId();

        if (path.contains("/alert")) {
            alertSessions.put(id, session);
            log.info("【WS-Alert】 连接建立 sessionId={}, 在线数={}", id, alertSessions.size());
        } else {
            streamSessions.put(id, session);
            log.info("【WS-Stream】 连接建立 sessionId={}, 在线数={}", id, streamSessions.size());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String id = session.getId();
        boolean removed = streamSessions.remove(id) != null;
        if (!removed) {
            alertSessions.remove(id);
        }
        log.info("【WS】 连接关闭 sessionId={}, streamSessions={}, alertSessions={}",
                id, streamSessions.size(), alertSessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // 客户端可发送控制消息，例如 {"action":"ping"} 用于心跳保活
        String payload = message.getPayload();
        if ("{\"action\":\"ping\"}".equals(payload) || "ping".equals(payload)) {
            try {
                session.sendMessage(new TextMessage("{\"action\":\"pong\"}"));
            } catch (IOException e) {
                log.warn("【WS】 心跳响应失败 sessionId={}", session.getId());
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("【WS】 传输异常 sessionId={}", session.getId(), exception);
        streamSessions.remove(session.getId());
        alertSessions.remove(session.getId());
    }

    // ==================== 广播推送 ====================

    /**
     * 推送 IoT 传感器数据到所有 stream 订阅者
     */
    public void broadcastStream(String message) {
        TextMessage textMessage = new TextMessage(message);
        streamSessions.values().removeIf(session -> {
            if (!session.isOpen()) return true;
            try {
                session.sendMessage(textMessage);
                return false;
            } catch (IOException e) {
                log.warn("【WS-Stream】 推送失败 sessionId={}", session.getId());
                return true;
            }
        });
    }

    /**
     * 推送 BOG 告警到所有 alert 订阅者
     */
    public void broadcastAlert(String message) {
        TextMessage textMessage = new TextMessage(message);
        alertSessions.values().removeIf(session -> {
            if (!session.isOpen()) return true;
            try {
                session.sendMessage(textMessage);
                return false;
            } catch (IOException e) {
                log.warn("【WS-Alert】 推送失败 sessionId={}", session.getId());
                return true;
            }
        });
    }

    /** 当前 stream 订阅数 */
    public int getStreamCount() { return streamSessions.size(); }

    /** 当前 alert 订阅数 */
    public int getAlertCount() { return alertSessions.size(); }

    // ==================== 事件监听 ====================

    @EventListener
    public void onSensorData(SensorDataEvent event) {
        broadcastStream(event.getRawData());
    }

    @EventListener
    public void onGpsLocation(GpsLocationEvent event) {
        broadcastStream(event.toJson());
    }

    @EventListener
    public void onBogHighRisk(BogHighRiskEvent event) {
        broadcastAlert(event.getAlertJson());
    }
}
