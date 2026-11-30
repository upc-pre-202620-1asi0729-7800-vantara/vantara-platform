package com.vantara.platform.iot.infrastructure.configuration;

import com.vantara.platform.iot.application.internal.configuration.IotProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables the {@code iot.*} properties and the schedulers of the IoT context (simulation, interval flush and
 * retention). The simulation scheduler only exists with {@code iot.simulation.enabled=true}.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(IotProperties.class)
public class IotConfiguration {
}
