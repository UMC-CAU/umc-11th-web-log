package com.umc.study.service;

import com.umc.study.auth.JwtProvider;
import com.umc.study.dto.LoginRequest;
import com.umc.study.dto.LoginResponse;
import com.umc.study.entity.Member;
import com.umc.study.exception.ApiException;
import com.umc.study.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final MemberRepository members;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        // 이메일 존재 여부를 노출하지 않도록 두 실패를 같은 응답으로 처리합니다.
        Member member = members.findByEmail(request.email())
                .filter(found -> matches(request.password(), found.getPassword()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "AUTH401_1",
                        "이메일 또는 비밀번호가 올바르지 않습니다."));
        return new LoginResponse(member.getMemberId(), "Bearer",
                jwtProvider.createAccessToken(member.getMemberId()), jwtProvider.getExpirationSeconds());
    }

    private boolean matches(String raw, String hash) {
        try {
            return passwordEncoder.matches(raw, hash);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
