package com.umc.study.controller;

import com.umc.study.config.SwaggerConfig;
import com.umc.study.config.SwaggerExamples;
import com.umc.study.dto.ApiResponse;
import com.umc.study.dto.AvailabilityResponse;
import com.umc.study.dto.MemberResponse;
import com.umc.study.dto.RatingResponse;
import com.umc.study.dto.SignUpRequest;
import com.umc.study.dto.UpdateMemberRequest;
import com.umc.study.interceptor.AuthInterceptor;
import com.umc.study.service.MemberQueryService;
import com.umc.study.service.MemberService;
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

import java.util.List;

@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
@Tag(name = "회원", description = "회원가입, 중복 확인, 내 정보 API")
public class MemberController {
    private final MemberQueryService service;
    private final MemberService memberService;

    @Operation(summary = "회원가입 · 토큰 불필요",
            description = "이메일, 비밀번호, 닉네임으로 회원을 등록합니다. 토큰 없이 호출하는 공개 API입니다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "회원가입 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.SIGN_UP_201))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON4001 · 이메일 형식, 비밀번호 규칙, 닉네임 길이 위반",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.COMMON4001))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "MEMBER4091 · 이메일 중복 / MEMBER4092 · 닉네임 중복",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "MEMBER4091", value = SwaggerExamples.MEMBER4091),
                            @ExampleObject(name = "MEMBER4092", value = SwaggerExamples.MEMBER4092)}))
    })
    @PostMapping
    public ResponseEntity<ApiResponse<MemberResponse>> signUp(@Valid @RequestBody SignUpRequest request) {
        return ResponseEntity.status(201)
                .body(ApiResponse.created("회원가입에 성공했습니다.", memberService.signUp(request)));
    }

    @Operation(summary = "내 정보 조회 · 토큰 필요", description = "토큰의 주인인 회원의 ID, 이메일, 닉네임을 조회합니다.")
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MY_INFO_200))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json", examples = {
                            @ExampleObject(name = "AUTH401_2", value = SwaggerExamples.AUTH401_2),
                            @ExampleObject(name = "AUTH401_3", value = SwaggerExamples.AUTH401_3)})),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "MEMBER4041 · 탈퇴 등으로 토큰의 회원이 없음",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MEMBER4041)))
    })
    @GetMapping("/me")
    public ApiResponse<MemberResponse> getMe(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId) {
        return ApiResponse.ok("내 정보를 조회했습니다.", memberService.getMe(memberId));
    }

    @Operation(summary = "내 정보 수정 · 토큰 필요", description = "토큰의 주인인 회원의 닉네임을 바꿉니다.")
    @SecurityRequirement(name = SwaggerConfig.BEARER_AUTH)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MY_INFO_200))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "COMMON4001 · 닉네임 누락 또는 길이 위반",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.COMMON4001))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "AUTH401_2 · 토큰 없음 / AUTH401_3 · 유효하지 않거나 만료된 토큰",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.AUTH401_2))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "MEMBER4092 · 다른 회원이 쓰는 닉네임",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MEMBER4092)))
    })
    @PatchMapping("/me")
    public ApiResponse<MemberResponse> updateMe(
            @Parameter(hidden = true) @RequestAttribute(AuthInterceptor.MEMBER_ID) Long memberId,
            @Valid @RequestBody UpdateMemberRequest request) {
        return ApiResponse.ok("내 정보를 수정했습니다.", memberService.updateMe(memberId, request));
    }

    @Operation(summary = "닉네임 중복 확인 · 토큰 불필요", description = "사용할 수 있는 닉네임이면 `available: true`입니다.")
    @GetMapping("/nickname/{nickname}")
    public AvailabilityResponse checkNickname(@Parameter(description = "확인할 닉네임", example = "영화조아")
                                              @PathVariable String nickname) {
        return service.checkNickname(nickname);
    }

    @Operation(summary = "이메일 중복 확인 · 토큰 불필요", description = "사용할 수 있는 이메일이면 `available: true`입니다.")
    @GetMapping("/email/{email}")
    public AvailabilityResponse checkEmail(@Parameter(description = "확인할 이메일", example = "challenger@umc.com")
                                           @PathVariable String email) {
        return service.checkEmail(email);
    }

    @Operation(summary = "유저별 평점 조회 · 토큰 불필요",
            description = "누구나 볼 수 있는 공개 목록입니다. 최신 평점부터 배열로 응답합니다(5주차 응답 형식 유지).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = SwaggerExamples.MEMBER_RATINGS_200))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "COMMON404 · 존재하지 않는 회원",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {"isSuccess": false, "code": "COMMON404", "message": "회원을 찾을 수 없습니다.", "result": null}""")))
    })
    @GetMapping("/{memberId}/ratings")
    public List<RatingResponse> ratings(@Parameter(description = "평점을 조회할 회원 ID", example = "1")
                                        @PathVariable Long memberId) {
        return service.getRatings(memberId);
    }
}