package com.mitac.rule_engine.infrastructure.persistence;

import com.mitac.rule_engine.domain.port.AppCusresPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * JDBC implementation of {@link AppCusresPort}.
 *
 * <p>SQL mirrors OnewayServEDI {@code AppDaoImpl.insertAppCusres()} exactly:
 * <pre>
 *   insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate)
 *   values (?, ?, ?, ?)
 * </pre>
 * Column types / names are identical to OnewayServEDI to ensure schema compatibility.
 */
@Repository
public class AppCusresJdbcRepository implements AppCusresPort {

    private static final Logger log = LoggerFactory.getLogger(AppCusresJdbcRepository.class);

    /** Date format identical to OnewayServEDI AppDaoImpl.ymdhms (yyyyMMddHHmmss → Sybase datetime). */
    private static final String DATE_FMT = "yyyyMMddHHmmss";

    private final JdbcTemplate jdbcTemplate;

    public AppCusresJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Insert into AppCUSRES.
     *
     * <p>Mirrors OnewayServEDI AppDaoImpl.insertAppCusres():
     * <ul>
     *   <li>CusresId  – unique identifier (UUID without dashes)</li>
     *   <li>PaxlstId  – PAXLSTId (recordReference / txn of the originating event)</li>
     *   <li>ReplyMessage – full CUSRES EDI reply string</li>
     *   <li>CreateDate – yyyyMMddHHmmss formatted timestamp</li>
     * </ul>
     */
    @Override
    public void insert(String cusresId, String paxlstId, String replyMessage) {
        String createDate = new SimpleDateFormat(DATE_FMT).format(new Date());

        String sql = "insert into AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate) " +
                     "values (?, ?, ?, ?)";

        log.info("insertAppCusres CusresId={} PaxlstId={} CreateDate={}", cusresId, paxlstId, createDate);
        log.debug("insertAppCusres SQL={} replyLength={}", sql, replyMessage == null ? 0 : replyMessage.length());

        int count = jdbcTemplate.update(sql, cusresId, paxlstId, replyMessage, createDate);
        if (count != 1) {
            log.error("insertAppCusres failed CusresId={} PaxlstId={} affectedRows={} SQL={}",
                    cusresId, paxlstId, count, sql);
            throw new RuntimeException("insertAppCusres failed: expected 1 row affected, got " + count);
        }
        log.info("insertAppCusres OK CusresId={}", cusresId);
    }
}
