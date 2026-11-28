package com.umc.study.service;

import com.umc.study.dto.CreateRatingRequest;
import com.umc.study.dto.UpdateRatingRequest;
import com.umc.study.entity.Member;
import com.umc.study.entity.Rating;
import com.umc.study.exception.ApiException;
import com.umc.study.repository.MemberRepository;
import com.umc.study.repository.RatingRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// [미션] 평점 서비스의 중복 등록/소유자 판단을 가짜 Repository로 검증합니다.
@ExtendWith(MockitoExtension.class)
class RatingServiceTest {
    @Mock MemberRepository memberRepository;
    @Mock RatingRepository ratingRepository;
    @InjectMocks RatingService ratingService;

    private Member member(long id, String nickname) {
        Member member = new Member(nickname + "@umc.com", "암호화된비밀번호", nickname);
        ReflectionTestUtils.setField(member, "memberId", id);
        return member;
    }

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
}
