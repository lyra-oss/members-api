package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.AfterEach;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;

abstract class JwtMdcFilterFixture {

    final JwtMdcFilter filter = new JwtMdcFilter();

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

}
