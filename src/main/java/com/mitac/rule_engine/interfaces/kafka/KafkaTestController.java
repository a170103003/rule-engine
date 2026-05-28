package com.mitac.rule_engine.interfaces.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mitac.rule_engine.application.AppCusresPreview;
import com.mitac.rule_engine.application.ScreeningCompletedUseCase;
import com.mitac.rule_engine.interfaces.kafka.dto.KafkaTestErrorResponse;
import com.mitac.rule_engine.interfaces.kafka.dto.KafkaTestSimulationResponse;
import com.mitac.rule_engine.interfaces.kafka.dto.ScreeningCompletedEventDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only HTTP entry that simulates one message arriving from topic apnr.screening.complete.iapi.
 */
@RestController
@RequestMapping("/api/kafka-test")
public class KafkaTestController {

    private static final Logger log = LoggerFactory.getLogger(KafkaTestController.class);
    private static final String TOPIC = "apnr.screening.complete.iapi";

    private final ScreeningCompletedUseCase screeningCompletedUseCase;
    private final ObjectMapper objectMapper;

    public KafkaTestController(ScreeningCompletedUseCase screeningCompletedUseCase) {
        this.screeningCompletedUseCase = screeningCompletedUseCase;
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @PostMapping(
            value = "/screening-completed/simulate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> simulate(@RequestBody String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            log.warn("Kafka test simulation received empty payload");
            return ResponseEntity.badRequest().body(new KafkaTestErrorResponse(TOPIC, "Request body is empty", rawJson));
        }

        try {
            ScreeningCompletedEventDto event = objectMapper.readValue(rawJson, ScreeningCompletedEventDto.class);
            log.info("Kafka test simulation request topic={} eventId={} flightNo={} immigrationType={} txn={}",
                    TOPIC, event.getEventId(), event.getFlightNo(), event.getImmigrationType(), event.getTxn());
            AppCusresPreview preview = screeningCompletedUseCase.preview(event);
            KafkaTestSimulationResponse response = new KafkaTestSimulationResponse(
                    TOPIC,
                    preview.replyMessage(),
                    preview.insertSql(),
                    preview.insertSqlPreview(),
                    preview.cusresId(),
                    preview.paxlstId(),
                    preview.createDate(),
                    event);
            log.info("Kafka test simulation response topic={} cusresId={} paxlstId={} replyLength={}",
                    TOPIC, preview.cusresId(), preview.paxlstId(), preview.replyMessage() == null ? 0 : preview.replyMessage().length());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Kafka test simulation failed: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new KafkaTestErrorResponse(TOPIC, e.getMessage(), rawJson));
        }
    }
}
