package com.mitac.rule_engine.interfaces.kafka.dto;

/**
 * Response payload returned by the rule-engine Kafka test endpoint.
 */
public record KafkaTestSimulationResponse(
        String topic,
        String replyMessage,
        String insertSql,
        String insertSqlPreview,
        String cusresId,
        String paxlstId,
        String createDate,
        ScreeningCompletedEventDto event
) {
}
