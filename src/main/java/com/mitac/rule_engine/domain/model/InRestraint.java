package com.mitac.rule_engine.domain.model;

/**
 * Value object representing an inbound restraint record from accurate-match lookup.
 */
public record InRestraint(
        String tableId,
        String fileType,
        String ctrlMark
) {
    public static InRestraint of(String tableId, String fileType, String ctrlMark) {
        return new InRestraint(tableId, fileType, ctrlMark);
    }
}
