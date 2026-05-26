package com.hydro.app;

import com.hydro.iot.event.BogHighRiskEvent;
import com.hydro.iot.event.GpsLocationEvent;
import com.hydro.iot.event.SensorDataEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SSE 实时推送端点
 * 替代 WebSocket，更兼容嵌入式 Tomcat
 */
@RestController
@RequestMapping("/api/ws")
public class SseEndpoint {

    private static final Logger log = LoggerFactory.getLogger(SseEndpoint.class);

    private static final List<SseEmitter> streamEmitters = new CopyOnWriteArrayList<>();
    private static final List<SseEmitter> alertEmitters = new CopyOnWriteArrayList<>();

    /**
     * IoT 传感器数据流订阅
     * 路径: GET /api/ws/iot/stream
     */
    @GetMapping(value = "/iot/stream", produces = {MediaType.TEXT_EVENT_STREAM_VALUE, MediaType.ALL_VALUE})
    public SseEmitter subscribeStream() {
        SseEmitter emitter = new SseEmitter(0L); // 无超时
        streamEmitters.add(emitter);
        emitter.onCompletion(() -> streamEmitters.remove(emitter));
        emitter.onTimeout(() -> streamEmitters.remove(emitter));
        emitter.onError(e -> streamEmitters.remove(emitter));
        log.info("【SSE】 IoT 数据流连接建立，在线数={}", streamEmitters.size());
        return emitter;
    }

    /**
     * BOG 风险告警推送订阅
     * 路径: GET /api/ws/iot/risk-alert
     */
    @GetMapping(value = "/iot/risk-alert", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeAlert() {
        SseEmitter emitter = new SseEmitter(0L);
        alertEmitters.add(emitter);
        emitter.onCompletion(() -> alertEmitters.remove(emitter));
        emitter.onTimeout(() -> alertEmitters.remove(emitter));
        emitter.onError(e -> alertEmitters.remove(emitter));
        log.info("【SSE】 BOG 告警推送连接建立，在线数={}", alertEmitters.size());
        return emitter;
    }

    /**
     * 推送 BOG 风险告警
     */
    public static void pushAlert(String message) {
        alertEmitters.removeIf(emitter -> {
            try {
                emitter.send(SseEmitter.event().data(message));
                return false;
            } catch (IOException e) {
                return true;
            }
        });
    }

    /**
     * 推送 IoT 传感器数据
     */
    public static void pushStream(String message) {
        streamEmitters.removeIf(emitter -> {
            try {
                emitter.send(SseEmitter.event().data(message));
                return false;
            } catch (IOException e) {
                return true;
            }
        });
    }

    @EventListener
    public void onBogHighRisk(BogHighRiskEvent event) {
        pushAlert(event.getAlertJson());
    }

    @EventListener
    public void onSensorData(SensorDataEvent event) {
        pushStream(event.getRawData());
    }

    @EventListener
    public void onGpsLocation(GpsLocationEvent event) {
        pushStream(event.toJson());
    }
}
