package com.agentic.trading.news.parser;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class TickerExtractorTest {

    private final TickerExtractor extractor = new TickerExtractor();

    @Test
    void resolves_new_mid_cap_tickers() {
        assertThat(extractor.resolve("PERSISTENT")).isEqualTo("PERSISTENT");
        assertThat(extractor.resolve("COFORGE")).isEqualTo("COFORGE");
        assertThat(extractor.resolve("MPHASIS")).isEqualTo("MPHASIS");
        assertThat(extractor.resolve("LTTS")).isEqualTo("LTTS");
        assertThat(extractor.resolve("COLPAL")).isEqualTo("COLPAL");
        assertThat(extractor.resolve("IRCON")).isEqualTo("IRCON");
    }

    @Test
    void extracts_by_company_name() {
        assertThat(extractor.extract("Persistent Systems reports strong Q4")).contains("PERSISTENT");
        assertThat(extractor.extract("Coforge wins $50M deal")).contains("COFORGE");
        assertThat(extractor.extract("Mphasis misses estimates")).contains("MPHASIS");
        assertThat(extractor.extract("Colgate-Palmolive India quarterly results")).contains("COLPAL");
    }

    @Test
    void returns_null_for_unknown() {
        assertThat(extractor.resolve("FAKECORP")).isNull();
    }
}
