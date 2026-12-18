package org.example.facenack.domain.post.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.like.repository.PostLikeRepository;
import org.example.facenack.domain.post.dto.PostDetailResponse;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.domain.post.dto.PostSortType;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.entity.PostStatus;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.post.repository.projection.PostDetailProjection;
import org.example.facenack.domain.post.repository.projection.PostSummaryProjection;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 커뮤니티 게시물 조회·삭제.
 *
 * <p>목록·상세는 비로그인도 볼 수 있다(와이어프레임 08). 로그인하지 않은 요청은 {@code viewerId} 가
 * null 로 들어오고, 그때 {@code liked} 는 전부 false 다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;

    /**
     * 커뮤니티 목록 (명세 4-2, 와이어프레임 08).
     *
     * <p>정렬 기준에 따라 타는 인덱스가 달라 리포지토리 메서드가 나뉘어 있다.
     */
    public PostListResponse getPosts(PostListRequest request, Long viewerId) {
        int offset = request.offsetOrDefault();
        int limit = request.limitOrDefault();

        List<PostSummaryProjection> rows = request.sortType() == PostSortType.LATEST
                ? postRepository.findPublicPostsOrderByLatest(offset, limit)
                : postRepository.findPublicPostsOrderByLikeCount(offset, limit);

        return PostListResponse.of(rows,
                findLikedPostIds(viewerId, rows),
                postRepository.countByStatus(PostStatus.PUBLIC),
                offset, limit);
    }

    /**
     * 게시물 상세 (명세 4-3, 와이어프레임 09).
     *
     * <p>없는 글과 숨겨진 글을 다른 코드로 구분한다. 숨겨진 글에는 "신고가 많이 들어와 숨겨진
     * 게시물이에요" 라는 전용 화면이 따로 있어서, 프론트가 둘을 가릴 수 있어야 한다.
     */
    public PostDetailResponse getPost(Long postId, Long viewerId) {
        PostDetailProjection projection = postRepository.findPublicDetailById(postId)
                .orElseThrow(() -> new CustomException(resolveMissingReason(postId)));

        boolean liked = viewerId != null
                && postLikeRepository.existsByPostIdAndMemberId(postId, viewerId);

        return PostDetailResponse.of(projection, liked);
    }

    /**
     * 게시물 삭제 (F-10-02 게시물 삭제, F-09-07 내 글·댓글 삭제).
     *
     * <p>hard delete 다. 댓글·좋아요는 FK 의 {@code ON DELETE CASCADE} 로 함께 지워지므로
     * 여기서 따로 지우지 않는다.
     *
     * <p>상세 조회와 달리 {@code status} 를 보지 않는다. 숨겨진 글은 상세(09)에서도 내 게시물(10)
     * 에서도 노출되지 않아 화면상 삭제 버튼이 뜨지 않지만, 작성자가 자기 글을 영영 지울 수 없게
     * 막을 이유는 없다.
     */
    @Transactional
    public void deletePost(Long postId, Long memberId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
        if (!post.isOwnedBy(memberId)) {
            throw new CustomException(ErrorCode.POST_FORBIDDEN);
        }
        postRepository.delete(post);
    }

    /**
     * 좋아요·댓글을 달 수 있는 게시물인지 확인한다. 아니면 예외를 던진다.
     *
     * <p>숨겨진 글은 "없음"과 같게 취급한다. 목록에도 상세에도 뜨지 않는 글에 좋아요나 댓글이
     * 달릴 이유가 없고, 숨김 사실을 굳이 알려줄 필요도 없다.
     */
    public void validatePublicPost(Long postId) {
        PostStatus status = postRepository.findStatusById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
        if (status != PostStatus.PUBLIC) {
            throw new CustomException(ErrorCode.POST_NOT_FOUND);
        }
    }

    /**
     * 목록에 실린 글 중 이 회원이 좋아요를 누른 것.
     *
     * <p>글마다 한 번씩 묻지 않고 한 번에 모아서 묻는다. 비로그인이거나 목록이 비면 질의하지 않는다
     * (빈 목록을 {@code IN} 에 넣으면 문법 오류다).
     */
    private Set<Long> findLikedPostIds(Long viewerId, List<PostSummaryProjection> rows) {
        if (viewerId == null || rows.isEmpty()) {
            return Set.of();
        }
        List<Long> postIds = rows.stream().map(PostSummaryProjection::getPostId).toList();
        return Set.copyOf(postLikeRepository.findLikedPostIds(viewerId, postIds));
    }

    /**
     * 상세 조회가 빈 결과일 때 사유를 가른다.
     *
     * <p>조회가 실패한 경우에만 호출하므로 정상 경로에는 질의가 늘지 않는다.
     */
    private ErrorCode resolveMissingReason(Long postId) {
        return postRepository.findStatusById(postId)
                .filter(status -> status == PostStatus.BLINDED)
                .map(status -> ErrorCode.POST_BLINDED)
                .orElse(ErrorCode.POST_NOT_FOUND);
    }
}
