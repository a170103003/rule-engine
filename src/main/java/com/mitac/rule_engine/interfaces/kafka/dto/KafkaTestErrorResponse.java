package com.mitac.rule_engine.interfaces.kafka.dto;

/**
 * Error payload returned by the rule-engine Kafka test endpoint.
 */
public record KafkaTestErrorResponse(
        String topic,
        String error,
        String rawJson
) {
}
