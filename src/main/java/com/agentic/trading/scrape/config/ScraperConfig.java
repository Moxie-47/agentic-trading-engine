package com.agentic.trading.scrape.config;

import com.agentic.trading.util.DomainRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ScraperConfig {

    /** Default politeness: at most 2 requests / second to any single domain. */
    @Bean
    public DomainRateLimiter scraperDomainRateLimiter() {
        return new DomainRateLimiter(2, Duration.ofSeconds(1));
    }
}
