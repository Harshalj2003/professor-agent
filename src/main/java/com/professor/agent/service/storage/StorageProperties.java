package com.professor.agent.service.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("agent.storage")
public class StorageProperties {

    private String location = "uploads";

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
