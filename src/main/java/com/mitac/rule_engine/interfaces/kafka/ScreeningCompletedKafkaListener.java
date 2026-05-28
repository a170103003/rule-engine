package com.mitac.rule_engine.interfaces.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mitac.rule_engine.application.ScreeningCompletedUseCase;
import com.mitac.rule_engine.interfaces.kafka.dto.ScreeningCompletedEventDto;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer that listens to topic {@code apnr.screening.complete.iapi}.
 *
 * <p>The same topic delivers three JSON variants (discriminated by {@code immigrationType}):
 * <ul>
 *   <li>{@code "1"} – 入境 (inbound)</li>
 *   <li>{@code "5"} – 出境 (outbound)</li>
 *   <li>{@code "3"} – 過境 (transit)</li>
 * </ul>
 *
 * <p>Routing and ERC rule evaluation are delegated to {@link ScreeningCompletedUseCase}.
 * AppCUSRES persistence is triggered by the use case after rule evaluation.
 */
@Component
public class ScreeningCompletedKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(ScreeningCompletedKafkaListener.class);

    private final ScreeningCompletedUseCase screeningCompletedUseCase;
    private final ObjectMapper objectMapper;

    public ScreeningCompletedKafkaListener(ScreeningCompletedUseCase screeningCompletedUseCase) {
        this.screeningCompletedUseCase = screeningCompletedUseCase;
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Consume one message from {@code apnr.screening.complete.iapi}.
     *
     * <p>Message value is a raw JSON string representing {@link ScreeningCompletedEventDto}.
     * Deserialization is done here so that the three immigrationType variants are transparently
     * handled by Jackson without requiring Kafka type headers.
     *
     * @param record  Kafka ConsumerRecord with String key and String JSON value
     */
    @KafkaListener(
            topics        = "${kafka.topic.screening-completed-event}",
            groupId       = "${spring.kafka.consumer.group-id}",
            containerFactory = "screeningKafkaListenerContainerFactory"
    )
    public void onScreeningCompleted(ConsumerRecord<String, String> record) {
        String rawJson = record.value();
        log.info("onScreeningCompleted: topic={} partition={} offset={} key={}",
                record.topic(), record.partition(), record.offset(), record.key());

        if (rawJson == null || rawJson.isBlank()) {
            log.warn("onScreeningCompleted: empty message at offset={}, skipped", record.offset());
            return;
        }

        try {
            ScreeningCompletedEventDto event =
                    objectMapper.readValue(rawJson, ScreeningCompletedEventDto.class);
            log.debug("onScreeningCompleted: deserialized event={}", event);
            screeningCompletedUseCase.handle(event);
            log.info("onScreeningCompleted: processed eventId={} flightNo={} immigrationType={} txn={}",
                    event.getEventId(), event.getFlightNo(), event.getImmigrationType(), event.getTxn());
        } catch (Exception e) {
            log.error("onScreeningCompleted: deserialization or processing error at offset={}: {}",
                    record.offset(), e.getMessage(), e);
            // Per business agreement: log and skip — do not throw to avoid infinite retry on bad JSON
        }
    }
}
