package com.mitac.rule_engine.domain.model;

import java.time.LocalDateTime;

/**
 * Metadata used to build the CUSRES reply body.
 * These fields mirror the data required by Oneway's NonGroup header/footer.
 */
public record ReplyMessageMetadata(
        String senderId,
        String receiverId,
        String messageReference,
        String transactionReference,
        LocalDateTime messageDateTime,
        String messageSpec
) {
    public static ReplyMessageMetadata of(String senderId,
                                          String receiverId,
                                          String messageReference,
                                          String transactionReference,
                                          LocalDateTime messageDateTime) {
        return new ReplyMessageMetadata(
                senderId,
                receiverId,
                messageReference,
                transactionReference,
                messageDateTime,
                "CUSRES:D:05B:UN:IATA");
    }
}
