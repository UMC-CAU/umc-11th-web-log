package com.umc.movie.service;

import com.umc.movie.dto.AvailabilityResponse;
import com.umc.movie.dto.RatingResponse;
import com.umc.movie.exception.ApiException;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.repository.RatingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberQueryService {
    private final MemberRepository members;
    private final RatingRepository ratings;

    public AvailabilityResponse checkNickname(String nickname) {
        return new AvailabilityResponse(!members.existsByNickname(nickname));
    }
    public AvailabilityResponse checkEmail(String email) {
        return new AvailabilityResponse(!members.existsByEmail(email));
    }
    public List<RatingResponse> getRatings(Long memberId) {
        if (!members.existsById(memberId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "MEMBER404_1", "해당 회원을 찾을 수 없습니다.");
        }
        return ratings.findByMemberMemberIdOrderByCreatedAtDescRatingIdDesc(memberId)
                .stream().map(RatingResponse::from).toList();
    }
}
