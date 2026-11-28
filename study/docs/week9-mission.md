# 9주차 백엔드 미션 — Swagger 문서화와 테스트 코드

> 브랜치: `week9-backend` · 스택: Spring Boot 4.1 / springdoc-openapi 3.2.1 / JUnit 5 + Mockito / H2(테스트 전용)
>
> Swagger UI: `http://localhost:8080/swagger-ui.html` · OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## 1. 이번 주에 한 일 한눈에 보기

| 구분 | 내용 | 결과물 |
| --- | --- | --- |
| 실습 1 | springdoc 추가, `SwaggerConfig`에 문서 표지와 `bearerAuth` 등록 | 브라우저에서 열리는 API 문서 |
| 실습 2 | 회원가입/로그인에 `@Tag`·`@Operation`·`@Schema(example)` | 공개 API 설명과 요청 예시 |
| 실습 3 | 즐겨찾기 등록에 `@SecurityRequirement`와 실패 응답(`@ApiResponses`) | 자물쇠 표시, 201/400/401/409 예시 |
| 실습 4 | `FavoriteServiceTest` (Mockito) | 단위 테스트 2개 |
| 실습 5 | `FavoriteApiTest` (MockMvc + H2) | 통합 테스트 4개 + Swagger 공개 확인 1개 |
| 실습 6 | 중복 검사를 지우고 테스트 실행 | 실패 화면 |
| **필수 미션** | 평점·내 정보·즐겨찾기 API 문서화, `RatingServiceTest` 2개, `RatingApiTest` 2개 | 문서 화면, 테스트 통과 화면 |
| **선택 미션** | `MovieRecordTransactionTest` — 실패 시 평점까지 rollback되는지 증명 | 통과 화면, 트랜잭션 제거 시 실패 화면 |

전체 테스트 **50개 모두 통과**했다. 원래는 개발용 MySQL(3307)을 켜 둬야만 돌던 `BookApiTests`, `StudyApplicationTests` 9개도 테스트 전용 H2 설정을 붙여서 DB 없이 전부 돈다.

## 2. 워크북과 내 프로젝트가 달랐던 부분

워크북 예제를 그대로 옮기면 안 되는 부분이 있어서 내 프로젝트에 맞췄다.

| 워크북 | 내 프로젝트 (8주차까지) | 이번 주에 한 일 |
| --- | --- | --- |
| `springdoc ... 2.8.9` | Spring Boot **4.1** | Boot 4와 호환되는 **springdoc 3.2.1** 사용 (2.x는 Boot 3용) |
| 인터셉터가 `/**`를 잠그고 필요한 경로만 연다 | 보호할 경로만 고르는 방식 (`/favorites/**`, `/movie-records/**`) | Swagger 경로를 따로 열 필요가 없었다. 대신 새 보호 경로 `/ratings/**`, `/members/me`를 추가 |
| 7주차에 평점 API에서 `memberId`가 사라짐 (`POST /ratings`) | 아직 `/members/{memberId}/ratings` | 토큰 기반 `POST/PATCH/DELETE /ratings` 추가. 삭제 성공은 200. 이전 API는 `평점 (6주차 호환)` 태그로 분리하고 deprecated 표시 |
| `RATING409_1`, `RATING403_1` | `RATING4091`, `RATING4031` | 즐겨찾기(`FAVORITE409_1`)와 같은 형식으로 통일: `RATING409_1`, `RATING403_1`, `RATING404_1` |
| 내 정보 조회/수정 | 없음 | `GET /members/me`, `PATCH /members/me`(닉네임 변경) 추가 |
| `JwtUtil`, `Member.builder()` | `JwtProvider`, `new Member(...)` | 테스트 코드도 내 클래스에 맞춤 |

## 3. Swagger 문서화

### 3-1. 설정 (`config/SwaggerConfig.java`)

```java
@Bean
public OpenAPI movieOpenAPI() {
    return new OpenAPI()
            .info(new Info().title("영화 평점 서비스 API").description("...").version("v1"))
            .components(new Components()
                    .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                            .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
}
```

- 태그 순서를 `인증 → 회원 → 평점 → 즐겨찾기 → 영화 기록` 순서로 고정했다(`OpenApiCustomizer`).
- 응답 예시 JSON은 `SwaggerExamples`에 상수로 모아 여러 API에서 재사용했다.
- 공통 응답 DTO 이름이 `ApiResponse`라서 Swagger의 `@ApiResponse`는 풀네임(`io.swagger.v3.oas.annotations.responses.ApiResponse`)으로 썼다.
- 토큰에서 꺼내는 `@RequestAttribute memberId`는 클라이언트가 보내는 값이 아니므로 `@Parameter(hidden = true)`로 문서에서 숨겼다.

### 3-2. 문서화한 API (토큰 필요 여부 + 실패 응답 코드)

| API | 한 줄 설명 | 토큰 | 성공 | 실패 (상태 · code) |
| --- | --- | :---: | --- | --- |
| `POST /members` | 회원가입 | ❌ | 201 | 400 `COMMON4001` · 409 `MEMBER4091`(이메일) / `MEMBER4092`(닉네임) |
| `POST /auth/login` | 이메일 로그인, Access Token 발급 | ❌ | 200 | 400 `COMMON4001` · 401 `AUTH401_1` |
| `GET /members/me` | 내 정보 조회 | 🔒 | 200 | 401 `AUTH401_2`/`AUTH401_3` · 404 `MEMBER4041` |
| `PATCH /members/me` | 내 정보(닉네임) 수정 | 🔒 | 200 | 400 `COMMON4001` · 401 `AUTH401_2` · 409 `MEMBER4092` |
| `GET /members/{memberId}/ratings` | 유저별 평점 조회 (공개 목록) | ❌ | 200 | 404 `COMMON404` |
| `POST /ratings` | 평점 등록 | 🔒 | 201 | 400 `COMMON4001` · 401 `AUTH401_2`/`AUTH401_3` · 409 `RATING409_1` |
| `PATCH /ratings/{ratingId}` | 평점 수정 (본인만) | 🔒 | 200 | 400 `COMMON4001` · 401 `AUTH401_2` · 403 `RATING403_1` · 404 `RATING404_1` |
| `DELETE /ratings/{ratingId}` | 평점 삭제 (본인만) | 🔒 | 200 | 401 `AUTH401_2` · 403 `RATING403_1` · 404 `RATING404_1` |
| `POST /favorites` | 즐겨찾기 등록 | 🔒 | 201 | 400 `COMMON4001` · 401 `AUTH401_2`/`AUTH401_3` · 409 `FAVORITE409_1` |
| `GET /favorites` | 내 즐겨찾기 조회 | 🔒 | 200 | 401 `AUTH401_2` |
| `GET /favorites/{movieId}` | 즐겨찾기 여부 조회 (안 했으면 `isFavorite: false`) | 🔒 | 200 | 401 `AUTH401_2` |
| `DELETE /favorites/{movieId}` | 즐겨찾기 해제 | 🔒 | 200 | 401 `AUTH401_2` · 404 `FAVORITE404_1` |
| `POST /movie-records` | 평점 + 즐겨찾기를 한 트랜잭션으로 저장 | 🔒 | 201 | 400 `COMMON4001` · 401 `AUTH401_2` · 409 `RATING409_1` / `FAVORITE409_1` |

## 4. 실습 인증

### Swagger 문서 화면 전체 목록 — 자물쇠가 토큰이 필요한 API

![Swagger 전체 목록](./evidence/week9/01-swagger-overview.png)

### 즐겨찾기 등록 API를 펼친 화면 — 설명, 요청 예시, 201/400/401/409

![즐겨찾기 등록 문서](./evidence/week9/02-favorite-post-docs.png)

### 회원가입(201) → 로그인(200)으로 토큰 받기

![회원가입 201](./evidence/week9/03-signup-201.png)
![로그인 200](./evidence/week9/04-login-200-token.png)

### Authorize 버튼에 토큰 넣기

![Authorize](./evidence/week9/05-authorize-token.png)

### `POST /favorites` 성공(201) → 같은 요청 한 번 더(409 `FAVORITE409_1`)

![즐겨찾기 201](./evidence/week9/06-favorite-201.png)
![즐겨찾기 409](./evidence/week9/07-favorite-409.png)

### 단위 테스트 + 통합 테스트 모두 통과

![전체 테스트 통과](./evidence/week9/14-test-all-pass.png)
![Gradle 테스트 리포트](./evidence/week9/15-test-report-pass.png)

### 실습 6 — 중복 검사를 지웠을 때

`FavoriteService.create`의 `FAVORITE409_1`을 던지는 `if` 블록을 주석 처리하고 `./gradlew test`를 실행했다.

![중복 검사 제거 시 실패](./evidence/week9/17-broken-duplicate-fail.png)
![실패 리포트](./evidence/week9/18-broken-duplicate-report.png)

**왜 실패했나 (한 문장):** 중복 검사가 사라지자 이미 즐겨찾기한 영화도 저장 단계까지 내려가서, 통합 테스트(`FavoriteApiTest`, `Week8ApiTests`)는 `FAVORITE409_1` 대신 DB UNIQUE 제약이 막은 `COMMON4091`을 받았고 단위 테스트(`FavoriteServiceTest`)는 기대한 `ApiException` 대신 가짜 저장 결과(null) 때문에 `NullPointerException`이 나서 빨간불이 됐다.

- 덤으로 `아직 즐겨찾기하지 않은 영화면 저장한다` 테스트도 `UnnecessaryStubbingException`으로 실패했다. "중복 여부를 확인한다"고 준비해 둔 가짜 동작이 한 번도 불리지 않았다는 뜻이라, 검사 코드가 사라진 것까지 Mockito가 잡아낸 셈이다.
- 주석을 원래대로 되돌리고 다시 돌려서 50개 모두 초록불인 것을 확인했다(위 통과 화면).

## 5. 🔥 필수 미션 — 문서 채우고 평점 API 테스트하기

### 문서화 결과

![회원 태그](./evidence/week9/08-docs-member.png)
![평점 태그](./evidence/week9/09-docs-rating.png)
![즐겨찾기 태그](./evidence/week9/10-docs-favorite.png)
![평점 등록 문서](./evidence/week9/11-rating-post-docs.png)

Swagger에서 토큰을 담아 `POST /ratings` → 201, 같은 영화에 한 번 더 → 409 `RATING409_1`:

![평점 등록 201](./evidence/week9/12-rating-201.png)
![평점 등록 409](./evidence/week9/13-rating-409.png)

### 단위 테스트 2개 — `src/test/java/com/umc/study/service/RatingServiceTest.java`

```java
@Test
@DisplayName("같은 영화에 평점을 중복 등록하면 409 RATING409_1 예외를 던지고 저장하지 않는다")
void createRatingWhenDuplicated() {
    // given: 회원 1이 영화 550에 이미 평점을 남긴 상황
    given(memberRepository.findById(1L)).willReturn(Optional.of(member(1L, "영화조아")));
    given(ratingRepository.existsByMemberMemberIdAndMovieId(1L, 550L)).willReturn(true);

    // when & then
    assertThatThrownBy(() -> ratingService.create(1L, new CreateRatingRequest(550L, 5, "또 남기기")))
            .isInstanceOf(ApiException.class)
            .extracting("status", "code")
            .containsExactly(HttpStatus.CONFLICT, "RATING409_1");
    verify(ratingRepository, never()).saveAndFlush(any(Rating.class));
}

@Test
@DisplayName("남의 평점을 수정하려 하면 403 RATING403_1 예외를 던지고 내용은 바뀌지 않는다")
void updateOthersRating() {
    // given: 평점 10번은 회원 2의 것이고, 회원 1이 수정하려는 상황
    Rating othersRating = new Rating(member(2L, "민서"), 550L, 3, "원래 후기");
    given(memberRepository.findById(1L)).willReturn(Optional.of(member(1L, "영화조아")));
    given(ratingRepository.findById(10L)).willReturn(Optional.of(othersRating));

    // when & then
    assertThatThrownBy(() -> ratingService.update(1L, 10L, new UpdateRatingRequest(1, "몰래 바꾸기")))
            .isInstanceOf(ApiException.class)
            .extracting("status", "code")
            .containsExactly(HttpStatus.FORBIDDEN, "RATING403_1");
    assertThat(othersRating.getScore()).isEqualTo((byte) 3);
    assertThat(othersRating.getComment()).isEqualTo("원래 후기");
}
```

### 통합 테스트 2개 — `src/test/java/com/umc/study/controller/RatingApiTest.java`

```java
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
```

### 테스트 통과 화면

![미션 테스트 통과](./evidence/week9/16-test-mission-rating.png)

**확인 포인트 체크**

- [x] 실패 응답은 상태 코드와 `code`를 같이 적었다 (문서 표, Swagger 응답 설명 `409 · RATING409_1 · ...`, 테스트의 `extracting("status", "code")`).
- [x] 테스트 이름(`@DisplayName`)만 읽어도 "어떤 상황에서 → 무엇이 나와야 하는지" 알 수 있게 given/when/then 문장으로 적었다.
- [x] 예외만 보지 않고 "저장하지 않았다", "내용이 바뀌지 않았다"까지 확인했다.

## 6. (선택) 트랜잭션이 진짜 되돌리는지 테스트로 증명하기

`src/test/java/com/umc/study/controller/MovieRecordTransactionTest.java`

내 `MovieRecordService`는 평점을 저장하기 **전에** 즐겨찾기 중복을 먼저 검사한다. 그래서 그냥 요청하면 평점은 처음부터 저장되지 않아 트랜잭션을 지워도 테스트가 통과해 버린다. 진짜 rollback을 보려면 "평점은 이미 저장했는데 즐겨찾기 저장에서 실패하는" 상황이 필요하다.

그래서 사전 검사만 `@MockitoSpyBean`으로 `false`를 돌려주게 했다. 동시 요청이 검사 직후에 즐겨찾기를 먼저 저장한 상황과 같다. 그러면 평점은 저장되고, 즐겨찾기 저장이 DB UNIQUE 제약에 걸린다. 이 경우에도 사용자에게는 `FAVORITE409_1`이 가도록 서비스에서 `DataIntegrityViolationException`을 바꿔 던지게 했다.

```java
@Test
@DisplayName("이미 즐겨찾기한 영화를 addToFavorites true로 기록하면 409 FAVORITE409_1이고 평점도 남지 않는다")
void movieRecordRollsBackRatingWhenFavoriteIsDuplicated() throws Exception {
    // given: 회원이 영화 13을 이미 즐겨찾기했고, 평점은 아직 0개다
    Member member = memberRepository.save(new Member(id + "@umc.com", "$2a$10$notUsedInThisTest", "tx" + id));
    favoriteRepository.save(Favorite.builder().member(member).movieId(13L).build());
    int before = ratingCount(member.getMemberId());
    doReturn(false).when(favoriteRepository).existsByMember_MemberIdAndMovieId(anyLong(), anyLong());

    // when
    mockMvc.perform(post("/movie-records")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(member.getMemberId()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"movieId\":13,\"score\":4,\"comment\":\"롤백될 평점\",\"addToFavorites\":true}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("FAVORITE409_1"));

    // then: 예외에서 멈추지 않고, 앞서 저장했던 평점까지 DB에 남지 않았는지 확인한다
    assertThat(ratingCount(member.getMemberId())).isEqualTo(before).isZero();
}
```

- 테스트 클래스에는 `@Transactional`을 붙이지 않았다. 테스트가 자기 트랜잭션으로 감싸면 서비스의 commit/rollback이 아니라 테스트의 rollback을 보게 되기 때문이다.
- 트랜잭션이 있을 때: 통과 (위 미션 테스트 화면의 `MovieRecordTransactionTest`).
- `MovieRecordService.create`의 `@Transactional`을 지웠을 때: **`expected: 0 but was: 1`** — 409는 똑같이 나오지만 평점 1개가 DB에 남았다. "예외가 났다"에서 멈췄다면 이 버그를 못 잡았을 것이다.

![트랜잭션 제거 시 실패](./evidence/week9/19-broken-transaction-fail.png)

## 7. 테스트 전용 메모리 DB (`src/test/resources/application.yaml`)

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:umc-test-${random.uuid};MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE
  sql:
    init:
      mode: always
      schema-locations: classpath:demo-schema.sql
  jpa:
    hibernate:
      ddl-auto: validate
jwt:
  secret: test-only-jwt-secret-for-context-loading-0123456789
```

- 워크북은 `ddl-auto: create-drop`인데, 내 `Rating`/`Member`는 `created_at`을 DB 기본값(`DEFAULT CURRENT_TIMESTAMP`)에 맡긴다. Hibernate가 만든 테이블에는 이 기본값이 없어서, 실제 스키마 파일(`demo-schema.sql`)로 테이블을 만들고 `validate`로 매핑을 검증했다.
- 테스트 클래스마다 Spring 컨텍스트가 따로 뜨면 같은 메모리 DB에 스키마를 두 번 만들다 `Table already exists`가 날 수 있어서, DB 이름에 `${random.uuid}`를 붙였다.

## 8. 실행 방법

```bash
# 테스트 (DB 설치 필요 없음)
./gradlew test

# 메모리 DB로 서버 실행 후 http://localhost:8080/swagger-ui.html
./gradlew bootRun --args='--spring.profiles.active=demo'
```

## 🎯 핵심 키워드

- **Swagger / OpenAPI**
  OpenAPI는 REST API를 설명하는 표준 규격(JSON/YAML)이고, Swagger UI는 그 문서를 사람이 보고 바로 호출해 볼 수 있게 그려 주는 화면이다. springdoc은 컨트롤러와 DTO를 읽어 OpenAPI 문서를 자동으로 만든다. 그래서 코드를 고치면 문서도 같이 바뀌어 손으로 쓴 명세처럼 어긋나지 않는다. 다만 "언제 쓰는지, 실패하면 무엇이 오는지, 토큰이 필요한지"는 코드만으로 알 수 없으니 `@Operation`, `@ApiResponses`, `@SecurityRequirement`로 사람이 채워야 한다.
- **단위 테스트**
  클래스 하나(주로 Service)의 판단만 떼어서 확인하는 테스트다. 나머지 협력 객체는 가짜로 바꾸기 때문에 DB 없이 밀리초 단위로 돈다. "로직이 틀렸다"를 알려 준다.
- **통합 테스트**
  요청부터 응답까지(인터셉터 → 검증 → 컨트롤러 → 서비스 → DB) 진짜로 흘려보내는 테스트다. URL 오타, 인증 경로 누락, DTO 검증 규칙처럼 "연결이 틀렸다"를 알려 준다. 느리고 준비할 것이 많아서 핵심 흐름 위주로 작성한다.
- **Mock, Stub**
  둘 다 테스트용 가짜 객체다. Stub은 "이렇게 물으면 이렇게 답해라"처럼 정해진 값만 돌려준다(`given(...).willReturn(...)`). Mock은 거기에 더해 "이 메서드가 불렸는지/몇 번 불렸는지"를 검증할 수 있다(`verify(repo, never()).saveAndFlush(...)`). Mockito의 `@Mock`은 둘 다 할 수 있다. `@MockitoSpyBean`은 진짜 객체를 감싸서 일부만 바꾸는 Spy다.
- **given-when-then**
  테스트를 "상황 준비 → 동작 실행 → 결과 확인" 세 덩어리로 나누는 작성법이다. 테스트 이름도 이 문장으로 지으면 실패했을 때 무엇이 깨졌는지 이름만 보고 알 수 있다.
- **회귀 테스트**
  예전에 되던 기능이 지금도 되는지 다시 확인하는 테스트다. 이번 주 실습 6에서 중복 검사를 지우자마자 4개 테스트가 바로 알려 준 것이 회귀 테스트의 가치다.

## 📢 학습 후기

- 지금까지 Postman으로 하나씩 눌러 보던 "토큰 없이 → 401, 중복 → 409"를 테스트 코드로 적어 두니, 코드를 고칠 때마다 명령어 하나로 50개가 다시 확인되는 게 가장 크게 와닿았다.
- 실습 6에서 일부러 중복 검사를 지워 봤는데, 통합 테스트는 409라는 상태 코드는 맞았지만 `code`가 `COMMON4091`이라서 실패했다. 상태 코드만 확인했다면 놓쳤을 차이다. 실패 응답은 상태 코드와 `code`를 함께 확인해야 한다는 걸 직접 느꼈다.
- 선택 미션에서 내 서비스는 사전 검사 덕분에 평점을 저장하기 전에 실패해서, 그냥 테스트를 짜면 트랜잭션을 지워도 통과해 버렸다. "이 테스트가 정말 무엇을 지켜 주는가"를 확인하려면 일부러 깨뜨려 봐야 한다는 걸 배웠다.
- 워크북과 버전(Spring Boot 4 → springdoc 3.x)이나 API 구조가 달라서 그대로 복사할 수 없었는데, 오히려 왜 그 설정이 필요한지 하나씩 이해하는 계기가 됐다.
