package com.umc.study.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;
import java.util.List;

@Configuration
public class SwaggerConfig {
    // 각 API에서 @SecurityRequirement(name = BEARER_AUTH)로 연결하는 인증 방식 이름입니다.
    public static final String BEARER_AUTH = "bearerAuth";

    // 문서 화면에서 로그인 → 회원 → 평점/즐겨찾기 순서로 읽히도록 컨트롤러의 @Tag 순서를 고정합니다.
    private static final List<String> TAG_ORDER = List.of(
            "인증", "회원", "평점", "즐겨찾기", "영화 기록", "평점 (6주차 호환)", "도서 (4주차 실습)", "대여 (4주차 실습)");

    @Bean
    public OpenAPI movieOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("영화 평점 서비스 API")
                        .description("""
                                UMC 11기 백엔드 워크북에서 만든 회원/평점/즐겨찾기 API 문서입니다.
                                자물쇠가 표시된 API는 `POST /auth/login`으로 받은 Access Token을
                                오른쪽 위 **Authorize** 버튼에 넣은 뒤 호출하세요.
                                """)
                        .version("v1"))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    @Bean
    public OpenApiCustomizer tagOrderCustomizer() {
        return openApi -> {
            if (openApi.getTags() != null) {
                openApi.getTags().sort(Comparator.comparingInt(tag -> {
                    int index = TAG_ORDER.indexOf(tag.getName());
                    return index < 0 ? TAG_ORDER.size() : index;
                }));
            }
        };
    }
}