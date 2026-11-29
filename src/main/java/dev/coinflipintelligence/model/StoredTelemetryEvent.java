package dev.coinflipintelligence.model;

public record StoredTelemetryEvent(String sessionId, TelemetryEvent event) {}
