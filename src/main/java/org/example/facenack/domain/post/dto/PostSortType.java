package org.example.facenack.domain.post.dto;

/**
 * 커뮤니티 목록 정렬 기준 (명세 4-2 의 {@code sort}).
 *
 * <p>정렬마다 타는 인덱스가 달라서 리포지토리 메서드도 따로 나뉘어 있다.
 */
public enum PostSortType {

    /** 누적 좋아요순. {@code sort} 를 생략하면 이 값이 쓰인다. */
    LIKE,

    /** 최신순 */
    LATEST
}
