package org.example.facenack.domain.comment.entity;

/**
 * 댓글 노출 상태.
 *
 * <p>게시물과 동일하게 삭제는 hard delete 이므로 DELETED 값은 두지 않는다.
 */
public enum CommentStatus {

    /** 정상 노출 */
    PUBLIC,

    /** 신고 누적으로 숨김 (F-09-06 자동 숨김) */
    BLINDED
}
