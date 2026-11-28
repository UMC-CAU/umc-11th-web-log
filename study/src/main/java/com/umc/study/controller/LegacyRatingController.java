package com.umc.study.controller;

import com.umc.study.dto.ApiResponse;
import com.umc.study.dto.CreateRatingRequest;
import com.umc.study.dto.UpdateRatingRequest;
import com.umc.study.service.RatingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// 6주차 프론트 연동 호환용입니다. 새 클라이언트는 토큰 기반 /ratings API(RatingController)를 사용합니다.
@RestController
@RequiredArgsConstructor
@RequestMapping("/members/{memberId}/ratings")
@Tag(name = "평점 (6주차 호환)", description = "경로의 memberId로 평점을 다루던 이전 API입니다. 새 코드는 `평점` 태그의 API를 사용하세요.")
public class LegacyRatingController {
    private final RatingService ratings;

    @Operation(summary = "[6주차 호환] 평점 등록 · 토큰 불필요", deprecated = true,
            description = "`POST /ratings`를 사용하세요.")
    @PostMapping
    public ResponseEntity<ApiResponse<Long>> create(
            @PathVariable Long memberId, @Valid @RequestBody CreateRatingRequest request) {
        return ResponseEntity.status(201)
                .body(ApiResponse.created("평점 등록에 성공했습니다.", ratings.create(memberId, request)));
    }

    @Operation(summary = "[6주차 호환] 평점 수정 · 토큰 불필요", deprecated = true,
            description = "`PATCH /ratings/{ratingId}`를 사용하세요.")
    @PatchMapping("/{ratingId}")
    public ApiResponse<Void> update(@PathVariable Long memberId, @PathVariable Long ratingId,
                                    @Valid @RequestBody UpdateRatingRequest request) {
        ratings.update(memberId, ratingId, request);
        return ApiResponse.ok("평점 수정에 성공했습니다.", null);
    }

    @Operation(summary = "[6주차 호환] 평점 삭제 · 토큰 불필요", deprecated = true,
            description = "204와 빈 본문을 응답합니다. `DELETE /ratings/{ratingId}`를 사용하세요.")
    @DeleteMapping("/{ratingId}")
    public ResponseEntity<Void> delete(@PathVariable Long memberId, @PathVariable Long ratingId) {
        ratings.delete(memberId, ratingId);
        return ResponseEntity.noContent().build();
    }
}