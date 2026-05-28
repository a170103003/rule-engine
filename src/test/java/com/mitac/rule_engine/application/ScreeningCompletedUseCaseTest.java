package com.mitac.rule_engine.application;

import com.mitac.rule_engine.domain.port.AppCusresPort;
import com.mitac.rule_engine.domain.service.InServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.OutServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.ReplyMessageComposer;
import com.mitac.rule_engine.interfaces.kafka.dto.AccurateMatchCompatDto;
import com.mitac.rule_engine.interfaces.kafka.dto.EntryCheckCompatDto;
import com.mitac.rule_engine.interfaces.kafka.dto.ScreeningCompletedEventDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreeningCompletedUseCaseTest {

    @Test
    void shouldConvert12DigitScreeningTimeTo10DigitDtmValue() {
        AtomicReference<String> capturedReply = new AtomicReference<>();
        AppCusresPort appCusresPort = (cusresId, paxlstId, replyMessage) -> capturedReply.set(replyMessage);

        ScreeningCompletedUseCase useCase = new ScreeningCompletedUseCase(
                new InServiceDecisionDomainService(),
                new OutServiceDecisionDomainService(),
                new ReplyMessageComposer(),
                appCusresPort);

        ScreeningCompletedEventDto event = inboundEvent("202605260802", "202605261135");
        useCase.handle(event);

        String reply = capturedReply.get();
        assertNotNull(reply);
        assertTrue(reply.contains("DTM+189:2605260802:201,"));
        assertTrue(reply.contains("DTM+232:2605261135:201,"));
    }

    @Test
    void shouldKeep10DigitDtmValueAsIs() {
        AtomicReference<String> capturedReply = new AtomicReference<>();
        AppCusresPort appCusresPort = (cusresId, paxlstId, replyMessage) -> capturedReply.set(replyMessage);

        ScreeningCompletedUseCase useCase = new ScreeningCompletedUseCase(
                new InServiceDecisionDomainService(),
                new OutServiceDecisionDomainService(),
                new ReplyMessageComposer(),
                appCusresPort);

        ScreeningCompletedEventDto event = inboundEvent("2605260802", "2605261135");
        useCase.handle(event);

        String reply = capturedReply.get();
        assertNotNull(reply);
        assertTrue(reply.contains("DTM+189:2605260802:201,"));
        assertTrue(reply.contains("DTM+232:2605261135:201,"));
    }

    private static ScreeningCompletedEventDto inboundEvent(String departTime, String arriveTime) {
        ScreeningCompletedEventDto event = new ScreeningCompletedEventDto();
        event.setEventId("evt-1");
        event.setFlightNo("BR289");
        event.setFlightDate("20260526");
        event.setDepartAirport("TPE");
        event.setArriveAirport("NRT");
        event.setDepartTime(departTime);
        event.setArriveTime(arriveTime);
        event.setAbo("P12345678920260526");
        event.setMainDocNo("P123456789");
        event.setImmigrationType("1");
        event.setStatus("COMPLETED");
        event.setTxn("TXN-ENTRY-1");
        event.setCompletedAt(LocalDateTime.of(2026, 5, 28, 9, 0));

        EntryCheckCompatDto entry = new EntryCheckCompatDto();
        entry.setRcode("0000");
        entry.setResult("OK");
        entry.setTxn("TXN-ENTRY-1");
        entry.setApplicantType("A");
        event.setEntryOrExitResponse(entry);

        AccurateMatchCompatDto accurate = new AccurateMatchCompatDto();
        accurate.setRcode("0000");
        accurate.setResult("OK");
        accurate.setTxn("TXN-ENTRY-1");
        accurate.setRestrains(Collections.emptyList());
        event.setAccurateMatchResponse(accurate);

        return event;
    }
}
