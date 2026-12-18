package org.example.facenack.domain.post.entity;

/**
 * 게시물 노출 상태.
 *
 * <p>삭제는 hard delete 이므로 DELETED 값은 두지 않는다.
 * 게시물을 지우면 행 자체가 사라지고, 댓글·좋아요는 FK 의 ON DELETE CASCADE 로 함께 삭제된다.
 */
public enum PostStatus {

    /** 정상 노출 */
    PUBLIC,

    /** 신고 누적으로 숨김 (F-09-06 자동 숨김) */
    BLINDED
}
