package com.agentic.trading.kite;

import com.agentic.trading.kite.entity.KiteSession;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KiteSessionAcquiredEventTest {

    @Test
    void event_exposesGivenSession() {
        KiteSession s = KiteSession.builder().id(99L).apiKey("k").accessToken("t").build();

        KiteSessionAcquiredEvent ev = new KiteSessionAcquiredEvent(s);

        assertThat(ev.session()).isSameAs(s);
        assertThat(ev.session().getId()).isEqualTo(99L);
    }
}
