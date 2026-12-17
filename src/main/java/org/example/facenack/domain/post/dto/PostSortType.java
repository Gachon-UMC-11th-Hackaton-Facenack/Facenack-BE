package org.example.facenack.domain.post.dto;

/**
 * 커뮤니티 목록 정렬 기준 (와이어프레임 08 상단 탭).
 *
 * <p>정렬마다 타는 인덱스가 달라서 리포지토리 메서드도 따로 나뉘어 있다.
 * 값이 늘어나면 {@code PostService} 의 분기도 같이 손봐야 한다.
 */
public enum PostSortType {

    /** 좋아요순. 요청에 sort 가 없으면 이 값이 쓰인다. */
    LIKES,

    /** 최신순 */
    LATEST
}
