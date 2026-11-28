package com.umc.study.service;

import com.umc.study.dto.CreateMovieRecordRequest;
import com.umc.study.dto.FavoriteResponse;
import com.umc.study.dto.MovieRecordResponse;
import com.umc.study.dto.RatingResponse;
import com.umc.study.entity.Favorite;
import com.umc.study.entity.Member;
import com.umc.study.entity.Rating;
import com.umc.study.exception.ApiException;
import com.umc.study.repository.FavoriteRepository;
import com.umc.study.repository.MemberRepository;
import com.umc.study.repository.RatingRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovieRecordService {
    private final MemberRepository members;
    private final RatingRepository ratings;
    private final FavoriteRepository favorites;
    private final EntityManager entityManager;

    // 평점과 즐겨찾기는 하나의 사용자 행동이므로 한 트랜잭션으로 묶습니다.
    // 어느 저장이든 런타임 예외로 실패하면 앞서 저장한 평점까지 rollback됩니다.
    @Transactional
    public MovieRecordResponse create(Long memberId, CreateMovieRecordRequest request) {
        Member member = members.findById(memberId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "MEMBER4041", "존재하지 않는 회원입니다."));

        if (ratings.existsByMemberMemberIdAndMovieId(memberId, request.movieId())) {
            throw new ApiException(HttpStatus.CONFLICT, "RATING409_1", "이미 이 영화에 평점을 남기셨습니다.");
        }
        if (request.addToFavorites()
                && favorites.existsByMember_MemberIdAndMovieId(memberId, request.movieId())) {
            throw new ApiException(HttpStatus.CONFLICT, "FAVORITE409_1", "이미 이 영화를 즐겨찾기하셨습니다.");
        }

        Rating rating = ratings.saveAndFlush(new Rating(member, request.movieId(),
                request.score(), request.comment()));

        FavoriteResponse favoriteResponse = null;
        if (request.addToFavorites()) {
            try {
                Favorite favorite = favorites.saveAndFlush(Favorite.builder()
                        .member(member).movieId(request.movieId()).build());
                favoriteResponse = FavoriteResponse.from(favorite);
            } catch (DataIntegrityViolationException exception) {
                // 사전 검사 직후 동시 요청이 먼저 즐겨찾기를 저장한 경우입니다. 같은 코드로 응답하고, 평점은 rollback됩니다.
                throw new ApiException(HttpStatus.CONFLICT, "FAVORITE409_1", "이미 이 영화를 즐겨찾기하셨습니다.");
            }
        }
        // 작성/수정 시각은 DB 기본값이므로 두 저장이 모두 끝난 뒤 다시 읽어 응답에 담습니다.
        entityManager.refresh(rating);
        return new MovieRecordResponse(RatingResponse.from(rating), favoriteResponse);
    }
}
