package com.mitac.rule_engine.domain.service;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.InRestraint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InServiceDecisionDomainServiceTest {

    private final InServiceDecisionDomainService service = new InServiceDecisionDomainService();

    @Test
    void shouldSkipWhenEntryRcodeNotSupported() {
        ErcDecision result = service.evaluate("9999", "NG", "F", null, List.of(), false);
        assertFalse(result.handled());
    }

    @Test
    void shouldClearForApplicantTypeT() {
        ErcDecision result = service.evaluate("0000", "OK", "T", null, List.of(), false);
        assertTrue(result.handled());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
        assertEquals("00", result.msgCode());
    }

    @Test
    void shouldReturn2ZWhenOnly2ZRestrainAndEnabled() {
        ErcDecision result = service.evaluate("0000", "OK", "F", "0000", 
                List.of(InRestraint.of("6", "E", "N")), true);
        assertEquals("ERC+2Z'FTX+22+++DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT'", result.erc());
        assertEquals("22", result.msgCode());
    }

    @Test
    void shouldReturn1ZWhenRestrainDefaultProhibited() {
        ErcDecision result = service.evaluate("0000", "OK", "F", "0000",
                List.of(InRestraint.of("6", "X", "")), true);
        assertEquals("ERC+1Z'FTX+99+++INBOUND PROHIBITED'", result.erc());
        assertEquals("99", result.msgCode());
    }

    @Test
    void shouldClearWhenTable4Appears() {
        ErcDecision result = service.evaluate("0000", "OK", "F", "0000",
                List.of(InRestraint.of("6", "X", ""), InRestraint.of("4", "", "")), true);
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
        assertEquals("00", result.msgCode());
    }

    @Test
    void shouldSetExceptionFor04Prefix() {
        ErcDecision result = service.evaluate("0000", "OK", "F", "0401", List.of(), true);
        assertTrue(result.exception());
        assertEquals("ERC+0Z'FTX+00+++STATUS IS CLEARED'", result.erc());
    }
}
