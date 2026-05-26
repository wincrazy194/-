package com.hydro.iot.event;

import org.springframework.context.ApplicationEvent;

public class SensorDataEvent extends ApplicationEvent {
    private final String rawData;

    public SensorDataEvent(Object source, String rawData) {
        super(source);
        this.rawData = rawData;
    }

    public String getRawData() {
        return rawData;
    }
}
