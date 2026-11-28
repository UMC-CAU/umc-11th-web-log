package com.umc.study.controller;

import com.umc.study.auth.JwtProvider;
import com.umc.study.entity.Favorite;
import com.umc.study.entity.Member;
import com.umc.study.repository.FavoriteRepository;
import com.umc.study.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// [선택 미션] POST /movie-records의 트랜잭션이 실패 시 평점까지 되돌리는지 증명합니다.
// 실제 commit/rollback을 확인해야 하므로 테스트 자체에는 @Transactional을 붙이지 않습니다.
@SpringBootTest
@AutoConfigureMockMvc
class MovieRecordTransactionTest {
    @Autowired MockMvc mockMvc;
    @Autowired MemberRepository memberRepository;
    @Autowired JwtProvider jwtProvider;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean FavoriteRepository favoriteRepository;

    private int ratingCount(long memberId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM rating WHERE member_id = ?", Integer.class, memberId);
    }

    @Test
    @DisplayName("이미 즐겨찾기한 영화를 addToFavorites true로 기록하면 409 FAVORITE409_1이고 평점도 남지 않는다")
    void movieRecordRollsBackRatingWhenFavoriteIsDuplicated() throws Exception {
        // given: 회원이 영화 13을 이미 즐겨찾기했고, 평점은 아직 0개다
        String id = UUID.randomUUID().toString().substring(0, 8);
        Member member = memberRepository.save(new Member(id + "@umc.com", "$2a$10$notUsedInThisTest", "tx" + id));
        favoriteRepository.save(Favorite.builder().member(member).movieId(13L).build());
        int before = ratingCount(member.getMemberId());
        // 사전 중복 검사를 통과시켜, 평점을 먼저 저장한 뒤 즐겨찾기 저장 단계에서 실패하는 상황을 만듭니다.
        // (동시 요청이 검사 직후 즐겨찾기를 먼저 저장한 경우와 같습니다.)
        doReturn(false).when(favoriteRepository).existsByMember_MemberIdAndMovieId(anyLong(), anyLong());

        // when: 평점 + 즐겨찾기를 한 번에 저장하면
        mockMvc.perform(post("/movie-records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(member.getMemberId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movieId\":13,\"score\":4,\"comment\":\"롤백될 평점\",\"addToFavorites\":true}"))
                // then: 즐겨찾기 중복으로 실패하고
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FAVORITE409_1"));

        // and: 예외에서 멈추지 않고, 앞서 저장했던 평점까지 DB에 남지 않았는지 확인한다
        assertThat(ratingCount(member.getMemberId())).isEqualTo(before).isZero();
    }
}
