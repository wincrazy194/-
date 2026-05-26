package com.hydro.app;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * WebSocket 状态查询接口
 */
@RestController
@RequestMapping("/api/ws")
public class WebSocketStatusController {

    private final WebSocketIotHandler handler;

    public WebSocketStatusController(WebSocketIotHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> wsStatus() {
        return ResponseEntity.ok(Map.of(
                "streamSubscribers", handler.getStreamCount(),
                "alertSubscribers", handler.getAlertCount()
        ));
    }
}
