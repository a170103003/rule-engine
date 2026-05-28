package com.mitac.rule_engine.interfaces.dto;

/**
 * JSON contract DTO for a single inbound restraint entry.
 */
public record InRestrainDto(
        String tableId,
        String fileType,
        String ctrlMark
) {}
