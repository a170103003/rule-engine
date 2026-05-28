package com.mitac.rule_engine.domain.model;

import java.time.LocalDateTime;

/**
 * Raw screening event snapshot used to build the reply payload.
 * This mirrors the completed screening result that drives ERC/FTX output.
 */
public record ScreeningEventSnapshot(
        String eventId,
        String flightNo,
        String flightDate,
        String mainDocNo,
        String immigrationType,
        String status,
        String txn,
        String erc,
        String msgCode,
        String ftxText,
        boolean handled,
        boolean exception,
        LocalDateTime completedAt
) {
    public static ScreeningEventSnapshot of(String eventId,
                                            String flightNo,
                                            String flightDate,
                                            String mainDocNo,
                                            String immigrationType,
                                            String status,
                                            String txn,
                                            String erc,
                                            String msgCode,
                                            String ftxText,
                                            boolean handled,
                                            boolean exception,
                                            LocalDateTime completedAt) {
        return new ScreeningEventSnapshot(eventId, flightNo, flightDate, mainDocNo, immigrationType,
                status, txn, erc, msgCode, ftxText, handled, exception, completedAt);
    }
}
