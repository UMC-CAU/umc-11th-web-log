package com.umc.movie.controller;

import com.umc.movie.dto.ApiResponse;
import com.umc.movie.dto.CreateRatingRequest;
import com.umc.movie.dto.UpdateRatingRequest;
import com.umc.movie.dto.RatingResponse;
import com.umc.movie.interceptor.AuthInterceptor;
import com.umc.movie.service.RatingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/ratings")
public class RatingController {
    private final RatingService ratings;

    @PostMapping
    public ResponseEntity<ApiResponse<RatingResponse>> create(
            @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Valid @RequestBody CreateRatingRequest request) {
        return ResponseEntity.status(201)
                .body(ApiResponse.created("평점 등록에 성공했습니다.", ratings.create(memberId, request)));
    }

    @PatchMapping("/{ratingId}")
    public ApiResponse<RatingResponse> update(@RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
                                    @PathVariable Long ratingId,
                                    @Valid @RequestBody UpdateRatingRequest request) {
        return ApiResponse.ok("평점 수정에 성공했습니다.", ratings.update(memberId, ratingId, request));
    }

    @DeleteMapping("/{ratingId}")
    public ResponseEntity<ApiResponse<Void>> delete(@RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
                                                   @PathVariable Long ratingId) {
        ratings.delete(memberId, ratingId);
        return ResponseEntity.ok(ApiResponse.ok("평점을 삭제했습니다.", null));
    }
}
