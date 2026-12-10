package com.izel.restaurante.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** Reloj inyectable: permite fijar la fecha en los tests. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
