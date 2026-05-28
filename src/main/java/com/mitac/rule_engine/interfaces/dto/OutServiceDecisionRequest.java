package com.mitac.rule_engine.interfaces.dto;

import java.util.List;

/**
 * JSON request body for POST /api/v1/apprules/out-service/decision.
 */
public record OutServiceDecisionRequest(
        String alRcode,
        String rrr,
        boolean transit,
        boolean out,
        boolean gotoChina,
        String nation,
        String accRcode,
        String accResult,
        String fzRcode,
        String fzResult,
        List<RestrainDto> accRestrains,
        List<RestrainDto> fzRestrains
) {}
