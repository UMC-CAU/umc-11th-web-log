package com.umc.study.config;

import com.umc.study.interceptor.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;

    // 4~6주차의 기존 공개 API 계약은 유지하고, 로그인한 회원 데이터 API만 보호합니다.
    // 보호할 경로만 고르는 방식이라 Swagger 경로(/swagger-ui/**, /v3/api-docs/**)는 따로 열지 않아도 공개됩니다.
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/members/me", "/ratings", "/ratings/**",
                        "/favorites", "/favorites/**", "/movie-records", "/movie-records/**");
    }
}
