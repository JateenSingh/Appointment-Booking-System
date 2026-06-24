package com.acme.booking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing ({@code @CreatedDate} / {@code @LastModifiedDate}).
 *
 * <p>Kept separate from the main application class so that web-layer slice tests
 * do not load JPA auditing infrastructure, while {@code @DataJpaTest} repository
 * tests can opt in by importing this configuration.</p>
 */
@Configuration
@EnableJpaAuditing
public class PersistenceConfig {
}
