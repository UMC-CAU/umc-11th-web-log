package com.umc.study.controller;

import com.umc.study.config.SwaggerConfig;
import com.umc.study.config.SwaggerExamples;
import com.umc.study.dto.ApiResponse;
import com.umc.study.dto.CreateRatingRequest;
import com.umc.study.dto.UpdateRatingRequest;
import com.umc.study.interceptor.AuthInterceptor;
import com.umc.study.service.RatingService;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "평점", description = "영화 평점 등록/수정/삭제 API. 조회는 `회원 > 유저별 평점 조회`를 사용하세요.")
public class RatingController {
    private final RatingService ratings;

    @Operation(summary = "평점 등록 · 토큰 필요", description = "토큰의 주인인 회원이 영화 하나에 1~5점 평점과 후기를 남깁니다.")
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
                    description = "등록 성공 · result는 새 평점 ID",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING_CREATE_201))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON4001 · 영화 ID/별점/후기 길이 규칙 위반",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.COMMON4001))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "AUTH401_2", value = SwaggerExamples.AUTH401_2),
                            @ExampleObject(name = "AUTH401_3", value = SwaggerExamples.AUTH401_3)})),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "RATING409_1 · 같은 영화에 이미 평점을 남김",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING409_1)))
    })
    @PostMapping("/ratings")
    public ResponseEntity<ApiResponse<Long>> create(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Valid @RequestBody CreateRatingRequest request) {
        return ResponseEntity.status(201)
                .body(ApiResponse.created("평점 등록에 성공했습니다.", ratings.create(memberId, request)));
    }

    @Operation(summary = "평점 수정 · 토큰 필요", description = "본인이 작성한 평점의 별점과 후기를 수정합니다.")
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING_OK_200))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON4001 · 별점/후기 길이 규칙 위반",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.COMMON4001))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.AUTH401_2))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = "RATING403_1 · 다른 회원의 평점",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING403_1))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "RATING404_1 · 존재하지 않는 평점",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING404_1)))
    })
    @PatchMapping("/ratings/{ratingId}")
    public ApiResponse<Void> update(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Parameter(description = "수정할 평점 ID", example = "1") @PathVariable Long ratingId,
            @Valid @RequestBody UpdateRatingRequest request) {
        ratings.update(memberId, ratingId, request);
        return ApiResponse.ok("평점 수정에 성공했습니다.", null);
    }

    @Operation(summary = "평점 삭제 · 토큰 필요", description = "본인이 작성한 평점을 삭제합니다. 성공하면 200과 `result: null`을 응답합니다.")
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "삭제 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING_DELETE_200))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.AUTH401_2))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = "RATING403_1 · 다른 회원의 평점",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING403_1))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "RATING404_1 · 존재하지 않는 평점",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.RATING404_1)))
    })
    @DeleteMapping("/ratings/{ratingId}")
    public ApiResponse<Void> delete(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Parameter(description = "삭제할 평점 ID", example = "1") @PathVariable Long ratingId) {
        ratings.delete(memberId, ratingId);
        return ApiResponse.ok("평점 삭제에 성공했습니다.", null);
    }
}
