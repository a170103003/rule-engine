package com.mitac.rule_engine.application;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Preview of the AppCUSRES insert generated from one screening-completed event.
 */
public record AppCusresPreview(
        String cusresId,
        String paxlstId,
        String replyMessage,
        String createDate
) {
    private static final String INSERT_SQL =
            "insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate) values (?, ?, ?, ?)";
    private static final DateTimeFormatter CREATE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    public static AppCusresPreview of(String cusresId, String paxlstId, String replyMessage) {
        return new AppCusresPreview(cusresId, paxlstId, replyMessage, CREATE_DATE_FMT.format(LocalDateTime.now()));
    }

    public String insertSql() {
        return INSERT_SQL;
    }

    public String insertSqlPreview() {
        return "insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate) values ("
                + sqlLiteral(cusresId) + ", "
                + sqlLiteral(paxlstId) + ", "
                + sqlLiteral(replyMessage) + ", "
                + sqlLiteral(createDate) + ")";
    }

    private static String sqlLiteral(String value) {
        if (value == null) {
            return "null";
        }
        return "'" + value.replace("'", "''") + "'";
    }
}
