package com.mitac.rule_engine.domain.model;

import java.util.Objects;

/**
 * Character translation profile mirroring ServiceChars.replyWithNewChars(...).
 * All replacements are applied sequentially in the same order as Oneway.
 */
public record EdiCharacterMapping(
        String fromSegmentSeparator,
        String toSegmentSeparator,
        String fromElementSeparator,
        String toElementSeparator,
        String fromValueSeparator,
        String toValueSeparator,
        String fromReleaseCharacter,
        String toReleaseCharacter,
        String fromDecimalCharacter,
        String toDecimalCharacter
) {
    public static EdiCharacterMapping identity() {
        return new EdiCharacterMapping(null, null, null, null, null, null, null, null, null, null);
    }

    public String applyTo(String source) {
        String result = source == null ? "" : source;
        result = replace(result, fromSegmentSeparator, toSegmentSeparator);
        result = replace(result, fromElementSeparator, toElementSeparator);
        result = replace(result, fromValueSeparator, toValueSeparator);
        result = replace(result, fromReleaseCharacter, toReleaseCharacter);
        result = replace(result, fromDecimalCharacter, toDecimalCharacter);
        return result;
    }

    private static String replace(String source, String from, String to) {
        if (source == null || from == null || to == null || Objects.equals(from, to)) {
            return source;
        }
        return source.replace(from, to);
    }
}
