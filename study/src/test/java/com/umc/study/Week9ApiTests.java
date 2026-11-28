package com.umc.study;

import com.umc.study.auth.JwtProvider;
import com.umc.study.entity.Member;
import com.umc.study.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 9주차에 추가한 토큰 기반 내 정보/평점 수정·삭제 API를 검증합니다.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Week9ApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired MemberRepository members;
    @Autowired JwtProvider jwtProvider;

    private String me;
    private String other;

    @BeforeEach
    void setUp() {
        me = token(members.save(new Member("me@umc.com", "$2a$10$notUsedInThisTest", "영화조아")));
        other = token(members.save(new Member("other@umc.com", "$2a$10$notUsedInThisTest", "민서")));
    }

    private String token(Member member) {
        return "Bearer " + jwtProvider.createAccessToken(member.getMemberId());
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) request.header("Authorization", token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(request);
    }

    private long createRating(String token) throws Exception {
        String response = call(post("/ratings"), token, "{\"movieId\":550,\"score\":5}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("result").asLong();
    }

    @Test
    @DisplayName("내 정보는 토큰 주인 기준으로 조회·수정되고, 다른 회원의 닉네임으로는 바꿀 수 없다")
    void myInfo() throws Exception {
        call(get("/members/me"), null, null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH401_2"));
        call(get("/members/me"), me, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email").value("me@umc.com"))
                .andExpect(jsonPath("$.result.nickname").value("영화조아"));

        call(patch("/members/me"), me, "{\"nickname\":\"민서\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER4092"));
        call(patch("/members/me"), me, "{\"nickname\":\"가\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON4001"));
        call(patch("/members/me"), me, "{\"nickname\":\"팝콘러버\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.result.nickname").value("팝콘러버"));
        call(get("/members/me"), me, null).andExpect(jsonPath("$.result.nickname").value("팝콘러버"));
    }

    @Test
    @DisplayName("토큰 기반 평점 수정·삭제는 본인만 할 수 있고, 삭제 성공은 200을 응답한다")
    void ratingUpdateAndDeleteUseTokenOwner() throws Exception {
        long ratingId = createRating(me);
        call(post("/ratings"), me, "{\"movieId\":550,\"score\":3}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RATING409_1"));

        call(patch("/ratings/" + ratingId), other, "{\"score\":1}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RATING403_1"));
        call(delete("/ratings/" + ratingId), other, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RATING403_1"));
        call(patch("/ratings/" + ratingId), null, "{\"score\":1}").andExpect(status().isUnauthorized());

        call(patch("/ratings/" + ratingId), me, "{\"score\":4,\"comment\":\"수정\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"));
        call(delete("/ratings/" + ratingId), me, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.result").isEmpty());
        call(delete("/ratings/" + ratingId), me, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RATING404_1"));
    }
}
