package com.mitac.rule_engine.interfaces.dto;

/**
 * JSON response body for POST /api/v1/apprules/out-service/decision.
 * {@code msgCode} and {@code theMsgCode} both exist by design for legacy compatibility.
 */
public record OutServiceDecisionResponse(
        boolean handled,
        String erc,
        String msgCode,
        String theMsgCode,
        boolean timeout,
        boolean exception,
        String tableIdAndTypeCode,
        String processLog
) {}
