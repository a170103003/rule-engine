package com.mitac.rule_engine.interfaces.dto;

import java.util.List;

/**
 * JSON request body for POST /api/v1/apprules/in-service/decision.
 * Field names preserved exactly for JSON contract compatibility with callers.
 */
public record InServiceDecisionRequest(
        String entryRcode,
        String entryResult,
        String entryTxn,
        String applicantType,
        String accurateRcode,
        String accurateResult,
        List<InRestrainDto> accurateRestrains,
        Boolean enable2z
) {}
