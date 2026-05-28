package com.mitac.rule_engine.interfaces.dto;

/**
 * JSON contract DTO for a single outbound restraint entry.
 */
public record RestrainDto(
        String tableId,
        String deal,
        String fileType,
        String dealChinese
) {}
