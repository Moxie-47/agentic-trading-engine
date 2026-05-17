package com.agentic.trading.beliefs.mutation;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BeliefMutationDtoTest {

    @Test
    void beliefMutation_builderPopulatesAllFields() {
        UUID causation = UUID.randomUUID();
        BeliefMutation m = BeliefMutation.builder()
            .type(BeliefMutationType.TICKER)
            .key("RELIANCE")
            .field("bullish_confidence")
            .delta(0.1)
            .reliabilityScore(0.9)
            .source("MarketRegimeAgent")
            .reasoning("trend shifted")
            .causationId(causation)
            .build();

        assertThat(m.getType()).isEqualTo(BeliefMutationType.TICKER);
        assertThat(m.getKey()).isEqualTo("RELIANCE");
        assertThat(m.getField()).isEqualTo("bullish_confidence");
        assertThat(m.getDelta()).isEqualTo(0.1);
        assertThat(m.getReliabilityScore()).isEqualTo(0.9);
        assertThat(m.getSource()).isEqualTo("MarketRegimeAgent");
        assertThat(m.getReasoning()).isEqualTo("trend shifted");
        assertThat(m.getCausationId()).isEqualTo(causation);
    }

    @Test
    void beliefMutationRecord_builderPopulatesAllFields() {
        Instant when = Instant.now();
        BeliefMutationRecord r = BeliefMutationRecord.builder()
            .at(when)
            .type("SECTOR").key("IT").field("momentum_confidence")
            .oldValue(0.5).newValue(0.6).delta(0.1)
            .source("AgentA").reasoning("flow up")
            .build();

        assertThat(r.getAt()).isEqualTo(when);
        assertThat(r.getType()).isEqualTo("SECTOR");
        assertThat(r.getKey()).isEqualTo("IT");
        assertThat(r.getField()).isEqualTo("momentum_confidence");
        assertThat(r.getOldValue()).isEqualTo(0.5);
        assertThat(r.getNewValue()).isEqualTo(0.6);
        assertThat(r.getDelta()).isEqualTo(0.1);
        assertThat(r.getSource()).isEqualTo("AgentA");
        assertThat(r.getReasoning()).isEqualTo("flow up");
    }

    @Test
    void beliefMutationType_valuesEnumeratesAllThree() {
        assertThat(BeliefMutationType.values())
            .containsExactly(BeliefMutationType.MARKET, BeliefMutationType.SECTOR, BeliefMutationType.TICKER);
    }
}
