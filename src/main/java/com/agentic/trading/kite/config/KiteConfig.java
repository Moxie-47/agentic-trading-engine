package com.agentic.trading.kite.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({KiteProperties.class, SyntheticFeedProperties.class})
public class KiteConfig {
}
