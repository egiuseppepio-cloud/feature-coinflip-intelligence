package dev.coinflipintelligence.model;
public record TelemetryEvent(String eventKey, long observedAt, String source, String eventType, String payload) {}
