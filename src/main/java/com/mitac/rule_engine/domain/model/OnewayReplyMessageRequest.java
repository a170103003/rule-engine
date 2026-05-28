package com.mitac.rule_engine.domain.model;

/**
 * Oneway-aligned request used to build a CUSRES ReplyMessage.
 *
 * <p>The caller supplies the raw screening snapshot plus the flight and passenger
 * values that Oneway previously read from its in-memory EDIdoer / NonGroup / LevelOne graph.
 */
public record OnewayReplyMessageRequest(
        ScreeningEventSnapshot screening,
        ReplyEnvelope envelope,
        FlightLeg flight,
        PassengerIdentifiers passenger,
        ReplyMessageBuildOptions buildOptions
) {
    public static OnewayReplyMessageRequest of(ScreeningEventSnapshot screening,
                                               ReplyEnvelope envelope,
                                               FlightLeg flight,
                                               PassengerIdentifiers passenger,
                                               ReplyMessageBuildOptions buildOptions) {
        return new OnewayReplyMessageRequest(screening, envelope, flight, passenger, buildOptions);
    }
}
