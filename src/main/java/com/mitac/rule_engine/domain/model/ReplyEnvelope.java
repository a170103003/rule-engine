package com.mitac.rule_engine.domain.model;

import java.time.LocalDateTime;

/**
 * Oneway-compatible envelope/header values used to construct UNB / UNG / UNH / UNZ.
 */
public record ReplyEnvelope(
        String unbSender,
        String unbReceiver,
        String unbReceiverQualifier,
        String unbControlReference,
        String unbApplication,
        String ungSender,
        String ungSenderQualifier,
        String ungReceiver,
        String groupReference,
        String unhReference,
        String unhControlReference,
        String unzReference,
        LocalDateTime messageDateTime
) {
    public static ReplyEnvelope of(String unbSender,
                                   String unbReceiver,
                                   String unbReceiverQualifier,
                                   String unbControlReference,
                                   String unbApplication,
                                   String ungSender,
                                   String ungSenderQualifier,
                                   String ungReceiver,
                                   String groupReference,
                                   String unhReference,
                                   String unhControlReference,
                                   String unzReference,
                                   LocalDateTime messageDateTime) {
        return new ReplyEnvelope(unbSender, unbReceiver, unbReceiverQualifier, unbControlReference,
                unbApplication, ungSender, ungSenderQualifier, ungReceiver, groupReference,
                unhReference, unhControlReference, unzReference, messageDateTime);
    }
}
