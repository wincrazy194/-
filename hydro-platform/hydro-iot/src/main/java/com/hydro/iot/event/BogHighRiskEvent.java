package com.hydro.iot.event;

import org.springframework.context.ApplicationEvent;

/**
 * BOG 高风险告警事件
 */
public class BogHighRiskEvent extends ApplicationEvent {
    private final String alertJson;

    public BogHighRiskEvent(Object source, String alertJson) {
        super(source);
        this.alertJson = alertJson;
    }

    public String getAlertJson() {
        return alertJson;
    }
}
