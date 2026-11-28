package com.umc.study.interceptor;

import com.umc.study.auth.JwtProvider;
import com.umc.study.dto.ApiResponse;
import com.umc.study.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// Authorization: Bearer {token}에서 회원 ID를 꺼내 요청 속성에 저장합니다.
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    public static final String MEMBER_ID = "memberId";
    private static final String BEARER = "Bearer ";

    private final JwtProvider jwtProvider;
    private final ObjectMapper mapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER) || header.length() == BEARER.length()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "AUTH401_2", "로그인이 필요합니다. 토큰을 확인해주세요.");
            return false;
        }
        try {
            request.setAttribute(MEMBER_ID, jwtProvider.getMemberId(header.substring(BEARER.length()).trim()));
            return true;
        } catch (ApiException exception) {
            writeError(response, exception.getStatus(), exception.getCode(), exception.getMessage());
            return false;
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(mapper.writeValueAsString(ApiResponse.failure(code, message)));
    }
}
