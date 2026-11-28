package com.umc.study.controller;

import com.umc.study.auth.JwtProvider;
import com.umc.study.dto.CreateRatingRequest;
import com.umc.study.entity.Member;
import com.umc.study.repository.MemberRepository;
import com.umc.study.repository.RatingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// [미션] 토큰 기반 평점 등록 API(POST /ratings)의 인증 흐름을 검증합니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RatingApiTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired MemberRepository memberRepository;
    @Autowired RatingRepository ratingRepository;
    @Autowired JwtProvider jwtProvider;

    private Member member;
    private String authorizationHeader;
    private final CreateRatingRequest request = new CreateRatingRequest(550L, 5, "다시 봐도 명작입니다.");

    @BeforeEach
    void setUp() {
        member = memberRepository.save(new Member("rater@umc.com", "$2a$10$notUsedInThisTest", "평점요정"));
        authorizationHeader = "Bearer " + jwtProvider.createAccessToken(member.getMemberId());
    }

    @Test
    @DisplayName("토큰 없이 평점을 등록하면 401과 AUTH401_2를 응답하고 저장하지 않는다")
    void createRatingWithoutToken() throws Exception {
        mockMvc.perform(post("/ratings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value("AUTH401_2"));

        assertThat(ratingRepository.existsByMemberMemberIdAndMovieId(member.getMemberId(), 550L)).isFalse();
    }

    @Test
    @DisplayName("토큰을 담아 평점을 등록하면 201과 새 평점 ID를 응답하고 토큰 주인의 평점으로 저장한다")
    void createRating() throws Exception {
        mockMvc.perform(post("/ratings")
                        .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isSuccess").value(true))
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result").isNumber());

        assertThat(ratingRepository.existsByMemberMemberIdAndMovieId(member.getMemberId(), 550L)).isTrue();
    }
}
