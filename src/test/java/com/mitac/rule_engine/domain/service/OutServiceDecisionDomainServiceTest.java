package com.mitac.rule_engine.domain.service;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.Restraint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OutServiceDecisionDomainServiceTest {

    private final OutServiceDecisionDomainService service = new OutServiceDecisionDomainService();

    @Test
    void shouldReturnClearedWhenNoRestrains() {
        ErcDecision result = baseEvaluate(List.of(), List.of());
        assertTrue(result.handled());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
        assertEquals("00", result.msgCode());
        assertEquals("00", result.theMsgCode());
    }

    @Test
    void shouldReturnProhibitedWhenContain6FExit() {
        ErcDecision result = baseEvaluate(
                List.of(Restraint.of("6", "F", null, "")), List.of());
        assertTrue(result.handled());
        assertEquals("99", result.msgCode());
        assertTrue(result.erc().contains("ERC+1Z"));
    }

    @Test
    void shouldTransitResetToClearedForInboundProhibited() {
        ErcDecision result = service.evaluate(
                "0000", ":1", true, false, false, "TWN", "OK",
                List.of(Restraint.of("6", "F", null, "")), List.of());
        assertTrue(result.handled());
        assertEquals("00", result.msgCode());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
    }

    @Test
    void shouldReturnClearedExceptionWhenAlRcodeNot0000() {
        ErcDecision result = service.evaluate(
                "0301", "5", false, true, false, "TWN", "OK", List.of(), List.of());
        assertTrue(result.handled());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
        assertEquals("00", result.msgCode());
        assertTrue(result.exception());
    }

    @Test
    void shouldReturnClearedExceptionWhenAlRcodeStartsWith04() {
        ErcDecision result = service.evaluate(
                "0401", ":5", false, true, false, "TWN", "Rcode starts with 04",
                List.of(), List.of());
        assertTrue(result.handled());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
        assertEquals("00", result.msgCode());
        assertTrue(result.exception());
    }

    // -------------------------------------------------------------------------

    private ErcDecision baseEvaluate(List<Restraint> acc, List<Restraint> fz) {
        return service.evaluate("0000", ":5", false, true, false, "TWN", "OK", acc, fz);
    }
}
