package com.umc.movie;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.security.SecureRandom;
import java.util.Base64;

@ActiveProfiles("demo")
abstract class JwtTestSupport {
    protected static final String TEST_SECRET;
    static {
        byte[] bytes = new byte[64];
        new SecureRandom().nextBytes(bytes);
        TEST_SECRET = Base64.getEncoder().encodeToString(bytes);
    }

    @DynamicPropertySource
    static void testJwtProperties(DynamicPropertyRegistry registry) {
        // 실제 .env나 비밀키 없이도 테스트와 CI를 실행합니다.
        registry.add("jwt.secret", () -> TEST_SECRET);
        registry.add("jwt.access-expiration", () -> 3600);
    }
}
