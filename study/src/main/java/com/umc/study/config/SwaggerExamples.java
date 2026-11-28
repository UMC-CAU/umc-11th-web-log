package com.umc.study.config;

// Swagger 문서의 성공/실패 응답 예시입니다. 애노테이션에 넣기 위해 컴파일 타임 상수로 둡니다.
public final class SwaggerExamples {
    private SwaggerExamples() {}

    public static final String AUTH401_2 = """
            {"isSuccess": false, "code": "AUTH401_2", "message": "로그인이 필요합니다. 토큰을 확인해주세요.", "result": null}""";
    public static final String AUTH401_3 = """
            {"isSuccess": false, "code": "AUTH401_3", "message": "유효하지 않거나 만료된 토큰입니다.", "result": null}""";
    public static final String COMMON4001 = """
            {"isSuccess": false, "code": "COMMON4001", "message": "movieId: 영화 ID는 양수여야 합니다.", "result": null}""";
    public static final String MEMBER4041 = """
            {"isSuccess": false, "code": "MEMBER4041", "message": "존재하지 않는 회원입니다.", "result": null}""";

    public static final String SIGN_UP_201 = """
            {"isSuccess": true, "code": "COMMON201", "message": "회원가입에 성공했습니다.",
             "result": {"memberId": 1, "email": "challenger@umc.com", "nickname": "영화조아"}}""";
    public static final String MEMBER4091 = """
            {"isSuccess": false, "code": "MEMBER4091", "message": "이미 사용 중인 이메일입니다.", "result": null}""";
    public static final String MEMBER4092 = """
            {"isSuccess": false, "code": "MEMBER4092", "message": "이미 사용 중인 닉네임입니다.", "result": null}""";
    public static final String LOGIN_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "로그인에 성공했습니다.",
             "result": {"memberId": 1, "tokenType": "Bearer", "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "expiresIn": 3600}}""";
    public static final String AUTH401_1 = """
            {"isSuccess": false, "code": "AUTH401_1", "message": "이메일 또는 비밀번호가 올바르지 않습니다.", "result": null}""";
    public static final String MY_INFO_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "내 정보를 조회했습니다.",
             "result": {"memberId": 1, "email": "challenger@umc.com", "nickname": "영화조아"}}""";

    public static final String RATING_CREATE_201 = """
            {"isSuccess": true, "code": "COMMON201", "message": "평점 등록에 성공했습니다.", "result": 1}""";
    public static final String RATING_OK_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "평점 수정에 성공했습니다.", "result": null}""";
    public static final String RATING_DELETE_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "평점 삭제에 성공했습니다.", "result": null}""";
    public static final String RATING409_1 = """
            {"isSuccess": false, "code": "RATING409_1", "message": "이미 이 영화에 평점을 남기셨습니다.", "result": null}""";
    public static final String RATING403_1 = """
            {"isSuccess": false, "code": "RATING403_1", "message": "본인이 작성한 평점만 수정하거나 삭제할 수 있습니다.", "result": null}""";
    public static final String RATING404_1 = """
            {"isSuccess": false, "code": "RATING404_1", "message": "존재하지 않는 평점입니다.", "result": null}""";
    public static final String MEMBER_RATINGS_200 = """
            [{"ratingId": 1, "movieId": 550, "score": 5, "comment": "최고의 영화!",
              "createdAt": "2026-01-01T12:00:00", "updatedAt": "2026-01-01T12:00:00"}]""";

    public static final String FAVORITE_CREATE_201 = """
            {"isSuccess": true, "code": "COMMON201", "message": "즐겨찾기를 등록했습니다.",
             "result": {"favoriteId": 1, "movieId": 550, "createdAt": "2026-11-28T21:00:00"}}""";
    public static final String FAVORITE_LIST_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "내 즐겨찾기 목록을 조회했습니다.",
             "result": [{"favoriteId": 2, "movieId": 155, "createdAt": "2026-11-28T21:05:00"}]}""";
    public static final String FAVORITE_STATUS_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "즐겨찾기 여부를 조회했습니다.",
             "result": {"isFavorite": false}}""";
    public static final String FAVORITE_DELETE_200 = """
            {"isSuccess": true, "code": "COMMON200", "message": "즐겨찾기를 해제했습니다.", "result": null}""";
    public static final String FAVORITE409_1 = """
            {"isSuccess": false, "code": "FAVORITE409_1", "message": "이미 이 영화를 즐겨찾기하셨습니다.", "result": null}""";
    public static final String FAVORITE404_1 = """
            {"isSuccess": false, "code": "FAVORITE404_1", "message": "즐겨찾기한 영화를 찾을 수 없습니다.", "result": null}""";
    public static final String MOVIE_RECORD_201 = """
            {"isSuccess": true, "code": "COMMON201", "message": "영화 기록을 저장했습니다.",
             "result": {"rating": {"ratingId": 3, "movieId": 238, "score": 5, "comment": "다시 보고 싶은 영화입니다.",
                                   "createdAt": "2026-11-28T21:00:00", "updatedAt": "2026-11-28T21:00:00"},
                        "favorite": {"favoriteId": 4, "movieId": 238, "createdAt": "2026-11-28T21:00:00"}}}""";
}
