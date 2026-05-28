package com.mitac.rule_engine.domain.model;

/**
 * Passenger identifiers used in the group-4 part of the reply message.
 */
public record PassengerIdentifiers(
        String avf,
        String abo
) {
    public static PassengerIdentifiers of(String avf, String abo) {
        return new PassengerIdentifiers(avf, abo);
    }
}
