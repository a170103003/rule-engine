package com.mitac.rule_engine.interfaces.kafka;

import com.mitac.rule_engine.application.ScreeningCompletedUseCase;
import com.mitac.rule_engine.domain.port.AppCusresPort;
import com.mitac.rule_engine.domain.service.InServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.OutServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.ReplyMessageComposer;
import com.mitac.rule_engine.interfaces.kafka.dto.KafkaTestErrorResponse;
import com.mitac.rule_engine.interfaces.kafka.dto.KafkaTestSimulationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaTestControllerTest {

    @Test
    void shouldSimulateKafkaPayloadAndReturnReplyAndSql() {
        AppCusresPort port = (cusresId, paxlstId, replyMessage) -> {
        };
        ScreeningCompletedUseCase useCase = new ScreeningCompletedUseCase(
                new InServiceDecisionDomainService(),
                new OutServiceDecisionDomainService(),
                new ReplyMessageComposer(),
                port);
        KafkaTestController controller = new KafkaTestController(useCase);

        ResponseEntity<?> response = controller.simulate(sampleInboundJson());

        assertEquals(HttpStatusCode.valueOf(200), response.getStatusCode());
        KafkaTestSimulationResponse body = assertInstanceOf(KafkaTestSimulationResponse.class, response.getBody());
        assertEquals("apnr.screening.complete.iapi", body.topic());
        assertNotNull(body.replyMessage());
        assertTrue(body.replyMessage().contains("DTM+189:2605260802:201,"));
        assertTrue(body.replyMessage().contains("DTM+232:2605261135:201,"));
        assertEquals("insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate) values (?, ?, ?, ?)", body.insertSql());
        assertTrue(body.insertSqlPreview().contains("insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate) values ("));
        assertEquals("TXN-ENTRY-1", body.paxlstId());
        assertNotNull(body.event());
        assertEquals("BR289", body.event().getFlightNo());
    }

    @Test
    void shouldReturnBadRequestForInvalidJson() {
        AppCusresPort port = (cusresId, paxlstId, replyMessage) -> {
        };
        ScreeningCompletedUseCase useCase = new ScreeningCompletedUseCase(
                new InServiceDecisionDomainService(),
                new OutServiceDecisionDomainService(),
                new ReplyMessageComposer(),
                port);
        KafkaTestController controller = new KafkaTestController(useCase);

        ResponseEntity<?> response = controller.simulate("{not-json}");

        assertEquals(HttpStatusCode.valueOf(400), response.getStatusCode());
        KafkaTestErrorResponse body = assertInstanceOf(KafkaTestErrorResponse.class, response.getBody());
        assertEquals("apnr.screening.complete.iapi", body.topic());
        assertNotNull(body.error());
    }

    private static String sampleInboundJson() {
        return """
                {
                  "eventId": "3d2e8d9b-xxxx-xxxx-xxxx-xxxxxxxxxxxx",
                  "flightNo": "BR289",
                  "flightDate": "20260526",
                  "departAirport": "TPE",
                  "arriveAirport": "NRT",
                  "departTime": "202605260802",
                  "arriveTime": "202605261135",
                  "abo": "P12345678920260526",
                  "mainDocNo": "P123456789",
                  "immigrationType": "1",
                  "status": "COMPLETED",
                  "txn": "TXN-ENTRY-1",
                  "entryOrExitResponse": {
                    "rcode": "0000",
                    "result": "OK",
                    "txn": "TXN-ENTRY-1",
                    "applicantType": "A"
                  },
                  "accurateMatchResponse": {
                    "rcode": "0000",
                    "result": "OK",
                    "txn": "TXN-ENTRY-1",
                    "restrains": []
                  },
                  "accMatchOutResponse": null,
                  "fzMatchOutResponse": null,
                  "errorMessage": null,
                  "whiteListHit": false,
                  "whiteListSerialNo": null,
                  "blackListHit": false,
                  "blackListSerialNo": null,
                  "completedAt": "2026-05-28T09:00:00",
                  "paxlstGroupRef": null,
                  "paxlstInterchangeRef": null
                }
                """;
    }
}
