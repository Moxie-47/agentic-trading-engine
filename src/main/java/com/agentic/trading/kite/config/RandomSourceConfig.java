package com.agentic.trading.kite.config;

import com.agentic.trading.kite.RandomSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RandomSourceConfig {

    @Bean
    public RandomSource randomSource(@Value("${trading.synthetic-feed.seed:#{null}}") Long seed) {
        return seed == null ? new RandomSource.ThreadLocal() : new RandomSource.Seeded(seed);
    }
}
