package com.mitac.rule_engine.domain.model;

/**
 * Flight legs used in the group-3 part of the reply message.
 */
public record FlightLeg(
        String transactionReference,
        String flightReference,
        String departureDateTime,
        String arrivalDateTime,
        String departureAirport,
        String arrivalAirport
) {
    public static FlightLeg of(String transactionReference,
                               String flightReference,
                               String departureDateTime,
                               String arrivalDateTime,
                               String departureAirport,
                               String arrivalAirport) {
        return new FlightLeg(transactionReference, flightReference, departureDateTime, arrivalDateTime,
                departureAirport, arrivalAirport);
    }
}
