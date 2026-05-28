package com.mitac.rule_engine.domain.port;

/**
 * Domain-level port (outbound) for persisting AppCUSRES records.
 *
 * <p>Modelled after OnewayServEDI {@code AppDaoImpl.insertAppCusres()} — column names and
 * semantics are intentionally identical so that downstream SQL logic stays compatible.
 *
 * <p>Table: AppCUSRES (CusresId, PaxlstId, ReplyMessage, CreateDate)
 */
public interface AppCusresPort {

    /**
     * Insert one row into AppCUSRES.
     *
     * @param cusresId     unique identifier for this CUSRES record (UUID without dashes)
     * @param paxlstId     corresponding PAXLSTId (maps to recordReference / txn of the event)
     * @param replyMessage full CUSRES EDI reply string (built by ReplyMessageComposer)
     * @throws RuntimeException on any persistence failure
     */
    void insert(String cusresId, String paxlstId, String replyMessage);
}
