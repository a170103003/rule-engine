package com.mitac.rule_engine.domain.model;

/**
 * Options that emulate EDIdoer.getEdiReplyWithNewChar()/getEdiReplyWithDefaultChar()
 * and AppDaoImpl's DB sanitizing replace("'", ",").
 */
public record ReplyMessageBuildOptions(
        String tid,
        boolean includeTid,
        String una,
        boolean useNewChars,
        boolean sanitizeForDatabase,
        EdiCharacterMapping charMapping
) {
    public static ReplyMessageBuildOptions defaultOptions() {
        return new ReplyMessageBuildOptions(
                null,
                false,
                "UNA:+.? '",
                false,
                false,
                EdiCharacterMapping.identity());
    }
}
