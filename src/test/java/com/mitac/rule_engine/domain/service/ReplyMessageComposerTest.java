package com.mitac.rule_engine.domain.service;

import com.mitac.rule_engine.domain.model.EdiCharacterMapping;
import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.FlightLeg;
import com.mitac.rule_engine.domain.model.OnewayReplyMessageRequest;
import com.mitac.rule_engine.domain.model.PassengerIdentifiers;
import com.mitac.rule_engine.domain.model.ReplyEnvelope;
import com.mitac.rule_engine.domain.model.ReplyMessageBuildOptions;
import com.mitac.rule_engine.domain.model.ReplyMessageMetadata;
import com.mitac.rule_engine.domain.model.ScreeningEventSnapshot;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplyMessageComposerTest {

    private final ReplyMessageComposer composer = new ReplyMessageComposer();

    @Test
    void shouldComposeCusresLikeOnewayWithTidAndDatabaseSanitize() {
        ReplyMessageMetadata metadata = ReplyMessageMetadata.of(
                "TWNNIA",
                "AIRWAY",
                "MREF1",
                "TXN-1",
                LocalDateTime.of(2026, 5, 27, 10, 0));

        ErcDecision decision = ErcDecision.outbound(
                true,
                "ERC+2Z'FTX+22+++DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT'",
                "22",
                "22",
                false,
                false,
                "47",
                "reply2Z enabled");

        String reply = composer.compose(metadata, decision,
                new ReplyMessageBuildOptions(
                        "TID-123",
                        true,
                        "UNA:+.? '",
                        false,
                        true,
                        EdiCharacterMapping.identity()));

        assertTrue(reply.startsWith("TID=TID-123UNA:+.? ,UNB+UNOA:4+TWNNIA+AIRWAY+260527:1000+MREF1++APP,"));
        assertTrue(reply.contains("UNH+MREF1+CUSRES:D:05B:UN:IATA,"));
        assertTrue(reply.contains("RFF+TN:TXN-1:::1,"));
        assertTrue(reply.contains("ERP+2,"));
        assertTrue(reply.contains("ERC+2Z,"));
        assertTrue(reply.contains("FTX+22+++DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT,"));
        assertTrue(reply.contains("UNT+9+MREF1,"));
        assertTrue(reply.contains("UNZ+1+MREF1,"));
        assertFalse(reply.contains("'"), "DB-sanitized reply should not contain apostrophes");
    }

    @Test
    void shouldApplyNewCharacterMappingToWholeReply() {
        ReplyMessageMetadata metadata = ReplyMessageMetadata.of(
                "TWNNIA",
                "AIRWAY",
                "MREF2",
                "TXN-2",
                LocalDateTime.of(2026, 5, 27, 11, 30));

        ErcDecision decision = ErcDecision.inbound(
                true,
                "ERC+0Z'FTX+00+++STATUS IS CLEARED'",
                "00",
                "00",
                false,
                false,
                "clear");

        String reply = composer.compose(metadata, decision,
                new ReplyMessageBuildOptions(
                        null,
                        false,
                        "UNA:+.? '",
                        true,
                        false,
                        new EdiCharacterMapping("'", "~", null, null, null, null, null, null, null, null)));

        assertTrue(reply.startsWith("UNA:+.? 'UNB+UNOA:4+TWNNIA+AIRWAY+260527:1130+MREF2++APP~"));
        assertTrue(reply.contains("FTX+00+++STATUS IS CLEARED~"));
        assertTrue(reply.contains("UNA:+.? '"), "UNA prefix stays as provided, matching the Oneway pattern");
    }

    @Test
    void shouldBuildOnewayAlignedSampleLikeUserProvidedCase() {
        ScreeningEventSnapshot screening = ScreeningEventSnapshot.of(
                "uuid",
                "CI123",
                "20260527",
                "A12345678",
                "2",
                "COMPLETED",
                "TXN-XXXX",
                "ERC+0Z'FTX+00+++STATUS IS CLEARED'",
                "00",
                "STATUS IS CLEARED",
                true,
                false,
                LocalDateTime.of(2026, 5, 27, 10, 0));

        ReplyEnvelope envelope = ReplyEnvelope.of(
                "TWNIA",
                "ALTEA*CM",
                "ZZ",
                "T20251124001",
                "TWNIA",
                "TWNIA",
                "ZZ",
                "CHINA AIR",
                "TZ73330325",
                "1",
                "9",
                "TZ733303250001",
                LocalDateTime.of(2025, 3, 10, 7, 29));

        FlightLeg flight = FlightLeg.of(
                "IICI015620250311TPE291512:::001",
                "MT002",
                "2509200802",
                "2509201135",
                "TPE",
                "KIX");

        PassengerIdentifiers passenger = PassengerIdentifiers.of("SMAEVF", "MT002");

        String reply = composer.compose(OnewayReplyMessageRequest.of(
                screening,
                envelope,
                flight,
                passenger,
                new ReplyMessageBuildOptions(
                        "84a6a4551a8a4462a8df779fa74e01fe",
                        true,
                        "UNA:+.? '",
                        false,
                        true,
                        EdiCharacterMapping.identity())));

        String expected = "TID=84a6a4551a8a4462a8df779fa74e01feUNA:+.? ," +
                "UNB+UNOA:4+TWNIA+ALTEA*CM:ZZ+250310:0729+T20251124001++TWNIA," +
                "UNG+CUSRES+TWNIA:ZZ+CHINA AIR+250310:0729+TZ73330325+UN+D:05B," +
                "UNH+1+CUSRES:D:05B:UN:IATA+9," +
                "BGM+962," +
                "RFF+TN:IICI015620250311TPE291512:::001," +
                "RFF+AF:MT002," +
                "DTM+189:2509200802:201," +
                "DTM+232:2509201135:201," +
                "LOC+125+TPE," +
                "LOC+87+KIX," +
                "ERP+2," +
                "RFF+AVF:SMAEVF," +
                "RFF+ABO:MT002," +
                "ERC+0Z," +
                "FTX+00+++STATUS IS CLEARED," +
                "UNT+14+1," +
                "UNE+1+TZ73330325," +
                "UNZ+1+TZ733303250001,";

        assertEquals(expected, reply);
    }
}
