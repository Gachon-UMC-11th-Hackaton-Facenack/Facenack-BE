package org.example.facenack.domain.comment.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.comment.dto.CommentCreateRequest;
import org.example.facenack.domain.comment.dto.CommentCreateResponse;
import org.example.facenack.domain.comment.dto.CommentListResponse;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.entity.CommentStatus;
import org.example.facenack.domain.comment.repository.CommentRepository;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 게시물 댓글 조회·작성·삭제 (와이어프레임 09).
 *
 * <p>{@code post.comment_count} 는 "보이는 댓글 수"다. 작성하면 올리고, 지우면 내린다.
 * 신고 누적으로 가려진 댓글도 목록에서 빠지므로 가릴 때 같이 내려야 숫자가 맞는다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final PostService postService;

    /**
     * 댓글 목록.
     *
     * <p>게시물이 있는지 먼저 본다. 확인하지 않으면 없는 게시물에도 빈 목록과 200 이 내려간다.
     *
     * <p>{@code viewerId} 는 댓글마다 {@code isMine} 을 채우는 데 쓴다. 비로그인이면 전부 false 다.
     */
    public CommentListResponse getComments(Long postId, Long viewerId) {
        postService.validatePublicPost(postId);
        return CommentListResponse.of(commentRepository.findPublicCommentsByPostId(postId), viewerId);
    }

    /** 댓글 작성. 작성과 댓글 수 증가가 한 트랜잭션에 묶여 한쪽만 반영되지 않는다. */
    @Transactional
    public CommentCreateResponse createComment(Long postId, Long memberId, CommentCreateRequest request) {
        postService.validatePublicPost(postId);

        Comment comment = commentRepository.save(Comment.builder()
                .postId(postId)
                .memberId(memberId)
                .content(request.content())
                .build());

        postRepository.increaseCommentCount(postId);
        return new CommentCreateResponse(comment.getId());
    }

    /**
     * 댓글 삭제 (F-09-07 내 글·댓글 삭제). 본인 댓글만 지울 수 있다.
     *
     * <p>게시물과 마찬가지로 hard delete 다.
     *
     * <p>가려진(BLINDED) 댓글을 지울 때는 댓글 수를 내리지 않는다. 가리는 시점에 이미 한 번
     * 내려갔기 때문이고, 여기서 또 내리면 숫자가 실제보다 작아진다.
     *
     * <p>상태를 읽을 때 행을 잠근다. 잠그지 않으면 상태를 읽은 직후 신고 쪽이 그 댓글을 가려서,
     * 양쪽이 한 번씩 댓글 수를 깎는 순간이 생긴다.
     */
    @Transactional
    public void deleteComment(Long commentId, Long memberId) {
        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));
        if (!comment.isOwnedBy(memberId)) {
            throw new CustomException(ErrorCode.COMMENT_FORBIDDEN);
        }

        boolean wasVisible = comment.getStatus() == CommentStatus.PUBLIC;
        commentRepository.delete(comment);
        if (wasVisible) {
            postRepository.decreaseCommentCount(comment.getPostId());
        }
    }
}
