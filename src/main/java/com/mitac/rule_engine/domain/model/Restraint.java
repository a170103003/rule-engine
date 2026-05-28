package com.mitac.rule_engine.domain.model;

/**
 * Value object representing an outbound restraint record (from accurate-match or fuzzy-match).
 */
public record Restraint(
        String tableId,
        String deal,
        String fileType,
        String dealChinese
) {
    public static Restraint of(String tableId, String deal, String fileType, String dealChinese) {
        return new Restraint(tableId, deal, fileType, dealChinese);
    }
}
