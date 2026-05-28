package com.mitac.rule_engine.application;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.FlightLeg;
import com.mitac.rule_engine.domain.model.OnewayReplyMessageRequest;
import com.mitac.rule_engine.domain.model.PassengerIdentifiers;
import com.mitac.rule_engine.domain.model.ReplyEnvelope;
import com.mitac.rule_engine.domain.model.ReplyMessageBuildOptions;
import com.mitac.rule_engine.domain.model.ReplyMessageMetadata;
import com.mitac.rule_engine.domain.model.ScreeningEventSnapshot;
import com.mitac.rule_engine.domain.service.ReplyMessageComposer;
import org.springframework.stereotype.Service;

/**
 * Thin application layer facade for building ReplyMessage / AppCUSRES payloads.
 */
@Service
public class ReplyMessageUseCase {

    private final ReplyMessageComposer composer;

    public ReplyMessageUseCase(ReplyMessageComposer composer) {
        this.composer = composer;
    }

    public String compose(ReplyMessageMetadata metadata,
                          ErcDecision decision,
                          ReplyMessageBuildOptions options) {
        return composer.compose(metadata, decision, options);
    }

    public String compose(OnewayReplyMessageRequest request) {
        return composer.compose(request);
    }

    public String compose(ScreeningEventSnapshot screening,
                          ReplyEnvelope envelope,
                          FlightLeg flight,
                          PassengerIdentifiers passenger,
                          ReplyMessageBuildOptions options) {
        return composer.compose(OnewayReplyMessageRequest.of(screening, envelope, flight, passenger, options));
    }
}
