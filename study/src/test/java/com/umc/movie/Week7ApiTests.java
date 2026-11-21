package com.umc.movie;

import com.umc.movie.entity.Member;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.util.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:week7;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@Transactional
class Week7ApiTests extends JwtTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired MemberRepository members;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtUtil jwtUtil;
    @Autowired jakarta.persistence.EntityManager entityManager;

    private JsonNode body(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private ResultActions json(MockHttpServletRequestBuilder request, Object data) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(data)));
    }

    private Member register(String suffix) throws Exception {
        String email = suffix + "@example.com";
        json(post("/members"), Map.of("email", email, "password", "Umc!1234", "nickname", "회원" + suffix))
                .andExpect(status().isCreated());
        Member member = members.findByEmail(email).orElseThrow();
        // MockMvc 테스트의 공유 트랜잭션에서도 DB 기본값을 반영합니다.
        entityManager.refresh(member);
        return member;
    }

    private String login(Member member) throws Exception {
        JsonNode response = body(json(post("/auth/login"), Map.of("email", member.getEmail(), "password", "Umc!1234"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.result.nickname").value(member.getNickname()))
                .andExpect(jsonPath("$.result.password").doesNotExist()));
        return response.get("result").get("accessToken").asText();
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    private ResultActions failure(ResultActions result, int status, String code) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(jsonPath("$.isSuccess").value(false))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.result").isEmpty());
    }

    @Test void requiredTwoMemberScenario() throws Exception {
        Member a = register("a");
        Member b = register("b");
        String tokenA = login(a);
        String tokenB = login(b);
        JsonNode created = body(json(auth(post("/ratings"), tokenA),
                Map.of("movieId", 90077, "score", 5, "comment", "등록 후기"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result.createdAt").isNotEmpty()));
        long ratingId = created.get("result").get("ratingId").asLong();
        failure(json(auth(post("/ratings"), tokenA), Map.of("movieId", 90077, "score", 4)), 409, "RATING409_1");
        json(auth(patch("/ratings/{id}", ratingId), tokenA), Map.of("score", 3, "comment", "수정 후기"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.score").value(3));
        failure(json(auth(patch("/ratings/{id}", ratingId), tokenB), Map.of("score", 1)), 403, "RATING403_1");
        failure(mvc.perform(auth(delete("/ratings/{id}", ratingId), tokenB)), 403, "RATING403_1");
        failure(mvc.perform(get("/members/me")), 401, "AUTH401_2");
        failure(mvc.perform(auth(delete("/ratings/99999"), tokenA)), 404, "RATING404_1");
        mvc.perform(get("/members/{id}/ratings", a.getMemberId())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].score").value(3));
        mvc.perform(auth(delete("/ratings/{id}", ratingId), tokenA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("COMMON200"))
                .andExpect(jsonPath("$.result").isEmpty());
        mvc.perform(get("/members/{id}/ratings", a.getMemberId())).andExpect(jsonPath("$.length()").value(0));
    }

    @Test void tokenHasVerifiedIdentityAndOneHourExpiration() throws Exception {
        Member member = register("token");
        String token = login(member);
        var claims = Jwts.parser().verifyWith(testKey()).build().parseSignedClaims(token).getPayload();
        assertThat(claims.getSubject()).isEqualTo(member.getMemberId().toString());
        assertThat(claims.get("email", String.class)).isEqualTo(member.getEmail());
        assertThat(claims).doesNotContainKeys("password", "secret", "JWT_SECRET");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(3_600_000L);
        assertThat(jwtUtil.getMemberId(token)).isEqualTo(member.getMemberId());
    }

    @Test void unknownEmailAndWrongPasswordReturnTheSameFailure() throws Exception {
        Member member = register("fail");
        JsonNode unknown = body(failure(json(post("/auth/login"),
                Map.of("email", "unknown@example.com", "password", "wrong")), 401, "AUTH401_1"));
        JsonNode wrong = body(failure(json(post("/auth/login"),
                Map.of("email", member.getEmail(), "password", "wrong")), 401, "AUTH401_1"));
        assertThat(unknown).isEqualTo(wrong);
        failure(json(post("/auth/login"), Map.of("email", member.getEmail(), "password", "x".repeat(100))),
                401, "AUTH401_1");
    }

    @Test void loginValidatesPresenceButDoesNotReapplySignupPasswordRules() throws Exception {
        failure(json(post("/auth/login"), Map.of("email", "invalid", "password", "x")), 400, "COMMON4001");
        failure(json(post("/auth/login"), Map.of("email", "a@example.com", "password", " ")), 400, "COMMON4001");
        members.saveAndFlush(new Member("legacy@example.com", encoder.encode("old"), "기존회원"));
        json(post("/auth/login"), Map.of("email", "legacy@example.com", "password", "old"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.accessToken").isNotEmpty());
    }

    @Test void everyProtectedOperationRequiresAToken() throws Exception {
        failure(mvc.perform(get("/members/me")), 401, "AUTH401_2");
        failure(json(patch("/members/me"), Map.of("nickname", "새닉네임")), 401, "AUTH401_2");
        failure(json(post("/ratings"), Map.of("movieId", 88, "score", 5)), 401, "AUTH401_2");
        failure(json(patch("/ratings/1"), Map.of("score", 1)), 401, "AUTH401_2");
        failure(mvc.perform(delete("/ratings/1")), 401, "AUTH401_2");
        failure(mvc.perform(get("/members/me").header("Authorization", "Bearer ")), 401, "AUTH401_2");
        failure(mvc.perform(get("/members/me").header("Authorization", "Basic abc")), 401, "AUTH401_2");
    }

    @Test void malformedTamperedAndForeignTokensAreRejected() throws Exception {
        failure(mvc.perform(auth(get("/members/me"), "not-a-jwt")), 401, "AUTH401_3");
        String valid = jwtUtil.createAccessToken(1L, "a@example.com");
        String[] pieces = valid.split("\\.");
        String changedPayload = new String(Base64.getUrlDecoder().decode(pieces[1]), StandardCharsets.UTF_8)
                .replace("\"sub\":\"1\"", "\"sub\":\"2\"");
        String changed = pieces[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(changedPayload.getBytes(StandardCharsets.UTF_8)) + "." + pieces[2];
        assertThat(changed).isNotEqualTo(valid);
        failure(mvc.perform(auth(get("/members/me"), changed)), 401, "AUTH401_3");
        String foreign = Jwts.builder().subject("1").expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(Jwts.SIG.HS512.key().build()).compact();
        failure(mvc.perform(auth(get("/members/me"), foreign)), 401, "AUTH401_3");
    }

    @Test void expiredTokenHasItsOwnErrorCodeWithoutWaiting() throws Exception {
        String expired = Jwts.builder().subject("1").issuedAt(Date.from(Instant.now().minusSeconds(600)))
                .expiration(Date.from(Instant.now().minusSeconds(120))).signWith(testKey()).compact();
        failure(mvc.perform(auth(get("/members/me"), expired)), 401, "AUTH401_4");
    }

    @Test void invalidClaimsAreRejectedInsteadOfCausingAServerError() throws Exception {
        for (String subject : new String[]{"not-a-number", "0", "-1"}) {
            String token = Jwts.builder().subject(subject).expiration(Date.from(Instant.now().plusSeconds(3600)))
                    .signWith(testKey()).compact();
            failure(mvc.perform(auth(get("/members/me"), token)), 401, "AUTH401_3");
        }
        String noSubject = Jwts.builder().claim("email", "a@example.com")
                .expiration(Date.from(Instant.now().plusSeconds(3600))).signWith(testKey()).compact();
        failure(mvc.perform(auth(get("/members/me"), noSubject)), 401, "AUTH401_3");
        String noExpiration = Jwts.builder().subject("1").signWith(testKey()).compact();
        failure(mvc.perform(auth(get("/members/me"), noExpiration)), 401, "AUTH401_3");
    }

    @Test void profileUsesTokenIdentityAndAllowsOwnNicknameButRejectsOthers() throws Exception {
        Member member = register("profile");
        Member other = register("other");
        String token = login(member);
        mvc.perform(auth(get("/members/me"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.result.email").value(member.getEmail()))
                .andExpect(jsonPath("$.result.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.result.password").doesNotExist());
        json(auth(patch("/members/me"), token), Map.of("nickname", member.getNickname()))
                .andExpect(status().isOk());
        failure(json(auth(patch("/members/me"), token), Map.of("nickname", other.getNickname())), 409, "MEMBER409_1");
        for (String nickname : new String[]{" ", "가", "가".repeat(13)}) {
            failure(json(auth(patch("/members/me"), token), Map.of("nickname", nickname)), 400, "COMMON4001");
        }
        json(auth(patch("/members/me"), token), Map.of("nickname", "수정닉네임"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.nickname").value("수정닉네임"));
        assertThat(members.findById(other.getMemberId()).orElseThrow().getNickname()).isEqualTo(other.getNickname());
    }

    @Test void validTokenForMissingMemberReturns404() throws Exception {
        String token = jwtUtil.createAccessToken(999999L, "missing@example.com");
        failure(mvc.perform(auth(get("/members/me"), token)), 404, "MEMBER404_1");
        failure(json(auth(post("/ratings"), token), Map.of("movieId", 88, "score", 5)), 404, "MEMBER404_1");
    }

    @Test void oldMemberIdWriteRoutesCannotBeUsedToImpersonateSomeone() throws Exception {
        mvc.perform(post("/members/1/ratings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"movieId\":123,\"score\":5}")).andExpect(status().isMethodNotAllowed());
        mvc.perform(patch("/members/1/ratings/1")).andExpect(status().isNotFound());
        mvc.perform(delete("/members/1/ratings/1")).andExpect(status().isNotFound());
    }

    @Test void corsAllowsAuthorizationPreflightsOnAllNewEndpoints() throws Exception {
        for (String route : new String[]{"/auth/login", "/members/me", "/ratings", "/ratings/1"}) {
            mvc.perform(options(route).header("Origin", "http://localhost:5173")
                    .header("Access-Control-Request-Method", "PATCH")
                    .header("Access-Control-Request-Headers", "authorization,content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                    .andExpect(header().string("Access-Control-Allow-Headers", org.hamcrest.Matchers.containsString("authorization")));
        }
        mvc.perform(get("/does-not-exist")).andExpect(status().isNotFound());
    }

    private SecretKey testKey() {
        return Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }
}
