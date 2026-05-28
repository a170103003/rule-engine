package com.mitac.rule_engine.domain.model;

/**
 * Value object representing the ERC decision outcome produced by the domain rule engines.
 * ERC strings are business-critical protocol strings matching legacy APPServer expectations.
 */
public record ErcDecision(
        boolean handled,
        String erc,
        String msgCode,
        String theMsgCode,
        boolean timeout,
        boolean exception,
        String tableIdAndTypeCode,
        String processLog
) {

    /** Convenience factory for inbound decisions (no tableIdAndTypeCode). */
    public static ErcDecision inbound(boolean handled,
                                      String erc,
                                      String msgCode,
                                      String theMsgCode,
                                      boolean timeout,
                                      boolean exception,
                                      String processLog) {
        return new ErcDecision(handled, erc, msgCode, theMsgCode, timeout, exception, null, processLog);
    }

    /** Convenience factory for outbound decisions (includes tableIdAndTypeCode). */
    public static ErcDecision outbound(boolean handled,
                                       String erc,
                                       String msgCode,
                                       String theMsgCode,
                                       boolean timeout,
                                       boolean exception,
                                       String tableIdAndTypeCode,
                                       String processLog) {
        return new ErcDecision(handled, erc, msgCode, theMsgCode, timeout, exception, tableIdAndTypeCode, processLog);
    }
}
