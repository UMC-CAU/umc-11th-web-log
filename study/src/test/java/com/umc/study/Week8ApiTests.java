package com.umc.study;

import com.umc.study.repository.FavoriteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 트랜잭션 rollback을 실제 commit 기준으로 확인하기 위해 테스트 자체에는 @Transactional을 두지 않습니다.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:week8;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class Week8ApiTests {
    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean FavoriteRepository favorites;

    private record Login(long memberId, String token) {}

    private Login signUpAndLogin() throws Exception {
        int n = SEQ.incrementAndGet();
        String email = "week8-" + n + "@example.com";
        mvc.perform(post("/members").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(
                Map.of("email", email, "password", "Umc!1234", "nickname", "팔주차" + n))))
                .andExpect(status().isCreated());
        var result = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", email, "password", "Umc!1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tokenType").value("Bearer")).andReturn();
        var body = mapper.readTree(result.getResponse().getContentAsString()).get("result");
        return new Login(body.get("memberId").asLong(), body.get("accessToken").asString());
    }

    private ResultActions authed(MockHttpServletRequestBuilder request, Login login) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + login.token()));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private void failure(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.result").isEmpty());
    }

    private int count(String table, long memberId, long movieId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE member_id = ? AND movie_id = ?",
                Integer.class, memberId, movieId);
    }

    @Test void protectedApisRequireValidToken() throws Exception {
        failure(mvc.perform(json(post("/favorites"), "{\"movieId\":550}")), 401, "AUTH401_2");
        failure(mvc.perform(get("/favorites").header("Authorization", "Bearer not.a.token")), 401, "AUTH401_3");
        failure(mvc.perform(json(post("/movie-records"),
                "{\"movieId\":550,\"score\":5,\"addToFavorites\":true}")), 401, "AUTH401_2");
        failure(mvc.perform(json(post("/auth/login"),
                "{\"email\":\"noco@umc.com\",\"password\":\"Wrong!1234\"}")), 401, "AUTH401_1");
    }

    @Test void favoriteLifecycleUsesTokenMember() throws Exception {
        Login me = signUpAndLogin();
        Login other = signUpAndLogin();

        authed(get("/favorites/550"), me).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isFavorite").value(false));
        authed(json(post("/favorites"), "{\"movieId\":550}"), me).andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result.favoriteId").isNumber())
                .andExpect(jsonPath("$.result.movieId").value(550))
                .andExpect(jsonPath("$.result.createdAt").isNotEmpty());
        failure(authed(json(post("/favorites"), "{\"movieId\":550}"), me), 409, "FAVORITE409_1");
        authed(json(post("/favorites"), "{\"movieId\":155}"), me).andExpect(status().isCreated());
        failure(authed(json(post("/favorites"), "{\"movieId\":0}"), me), 400, "COMMON4001");

        authed(get("/favorites"), me).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(2))
                .andExpect(jsonPath("$.result[0].movieId").value(155))
                .andExpect(jsonPath("$.result[1].movieId").value(550));
        authed(get("/favorites"), other).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(0));
        authed(get("/favorites/550"), me).andExpect(jsonPath("$.result.isFavorite").value(true));
        failure(authed(delete("/favorites/550"), other), 404, "FAVORITE404_1");

        authed(delete("/favorites/550"), me).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.result").isEmpty());
        authed(get("/favorites/550"), me).andExpect(jsonPath("$.result.isFavorite").value(false));
        failure(authed(delete("/favorites/550"), me), 404, "FAVORITE404_1");
    }

    @Test void movieRecordSavesRatingAndFavoriteTogether() throws Exception {
        Login me = signUpAndLogin();
        String body = "{\"movieId\":238,\"score\":5,\"comment\":\"다시 보고 싶은 영화입니다.\",\"addToFavorites\":true}";
        authed(json(post("/movie-records"), body), me).andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result.rating.movieId").value(238))
                .andExpect(jsonPath("$.result.rating.score").value(5))
                .andExpect(jsonPath("$.result.rating.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.result.favorite.movieId").value(238));
        assertThat(count("rating", me.memberId(), 238)).isEqualTo(1);
        assertThat(count("favorite", me.memberId(), 238)).isEqualTo(1);

        failure(authed(json(post("/movie-records"), body), me), 409, "RATING409_1");
        assertThat(count("rating", me.memberId(), 238)).isEqualTo(1);
        assertThat(count("favorite", me.memberId(), 238)).isEqualTo(1);

        authed(json(post("/movie-records"), "{\"movieId\":680,\"score\":4,\"addToFavorites\":false}"), me)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result.favorite").isEmpty());
        assertThat(count("favorite", me.memberId(), 680)).isZero();
    }

    @Test void existingFavoriteBlocksRecordBeforeAnyRatingIsSaved() throws Exception {
        Login me = signUpAndLogin();
        authed(json(post("/favorites"), "{\"movieId\":13}"), me).andExpect(status().isCreated());
        failure(authed(json(post("/movie-records"), "{\"movieId\":13,\"score\":4,\"addToFavorites\":true}"), me),
                409, "FAVORITE409_1");
        assertThat(count("rating", me.memberId(), 13)).isZero();
    }

    @Test void failedFavoriteSaveRollsBackAlreadySavedRating() throws Exception {
        Login me = signUpAndLogin();
        // 사전 검사 이후 동시 요청이 먼저 즐겨찾기를 저장해 UNIQUE 제약에 걸린 상황을 재현합니다.
        doThrow(new DataIntegrityViolationException("uk_favorite_member_movie"))
                .when(favorites).saveAndFlush(any());

        failure(authed(json(post("/movie-records"), "{\"movieId\":424,\"score\":5,\"addToFavorites\":true}"), me),
                409, "FAVORITE409_1");
        assertThat(count("rating", me.memberId(), 424)).isZero();
        assertThat(count("favorite", me.memberId(), 424)).isZero();
    }
}
