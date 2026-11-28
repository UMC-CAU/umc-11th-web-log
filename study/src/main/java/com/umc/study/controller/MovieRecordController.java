package com.umc.study.controller;

import com.umc.study.config.SwaggerConfig;
import com.umc.study.config.SwaggerExamples;
import com.umc.study.dto.ApiResponse;
import com.umc.study.dto.CreateMovieRecordRequest;
import com.umc.study.dto.MovieRecordResponse;
import com.umc.study.interceptor.AuthInterceptor;
import com.umc.study.service.MovieRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "영화 기록", description = "평점과 즐겨찾기를 하나의 트랜잭션으로 저장하는 API")
public class MovieRecordController {
    private final MovieRecordService movieRecordService;

    @Operation(summary = "영화 기록 저장 · 토큰 필요", description = """
            평점을 저장하고, `addToFavorites`가 true면 즐겨찾기까지 함께 저장합니다.
            둘은 하나의 트랜잭션이라 즐겨찾기 저장이 실패하면 앞서 저장한 평점도 남지 않습니다.
            """)
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "저장 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MOVIE_RECORD_201))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON4001 · 영화 ID/별점/즐겨찾기 여부 규칙 위반",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.COMMON4001))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.AUTH401_2))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "RATING409_1 · 이미 평점을 남긴 영화 / FAVORITE409_1 · 이미 즐겨찾기한 영화 (평점도 저장되지 않음)",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "RATING409_1", value = SwaggerExamples.RATING409_1),
                            @ExampleObject(name = "FAVORITE409_1", value = SwaggerExamples.FAVORITE409_1)}))
    })
    @PostMapping("/movie-records")
    public ResponseEntity<ApiResponse<MovieRecordResponse>> create(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Valid @RequestBody CreateMovieRecordRequest request) {
        return ResponseEntity.status(201)
                .body(ApiResponse.created("영화 기록을 저장했습니다.", movieRecordService.create(memberId, request)));
    }
}