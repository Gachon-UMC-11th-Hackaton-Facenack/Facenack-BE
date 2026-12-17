package org.example.facenack.domain.post;

import org.example.facenack.domain.comment.dto.CommentCreateRequest;
import org.example.facenack.domain.comment.dto.CommentListResponse;
import org.example.facenack.domain.comment.entity.Comment;
import org.example.facenack.domain.comment.repository.CommentRepository;
import org.example.facenack.domain.comment.service.CommentService;
import org.example.facenack.domain.like.dto.PostLikeResponse;
import org.example.facenack.domain.like.repository.PostLikeRepository;
import org.example.facenack.domain.like.service.PostLikeService;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.post.dto.PostDetailResponse;
import org.example.facenack.domain.post.dto.PostListRequest;
import org.example.facenack.domain.post.dto.PostListResponse;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 커뮤니티 서비스 통합 테스트 (MySQL).
 *
 * <p>H2 가 아니라 MySQL 에 붙여서 돌린다. 리포지토리가 네이티브 쿼리라 방언이 다르면 의미가 없고,
 * 좋아요 중복 판정이 드라이버의 제약 위반 예외에 기대고 있어 실제 DB 에서만 확인된다.
 *
 * <p>{@code facenack_test} 데이터베이스가 있어야 돌아간다. 없으면 한 번 만들어 두면 된다
 * (계정 권한이 없으면 root 로):
 * {@code CREATE DATABASE facenack_test DEFAULT CHARACTER SET utf8mb4;}
 * {@code GRANT ALL ON facenack_test.* TO 'facenack'@'localhost';}
 * 실행은 {@code DB_USERNAME=... DB_PASSWORD=... ./gradlew mysqlIntegrationTest} 다.
 *
 * <p>클래스에 {@code @Transactional} 을 붙이지 않았다. 중복 좋아요 검증은 첫 번째 좋아요가 커밋된
 * 뒤 두 번째 요청이 따로 들어와야 하는데, 테스트 전체를 한 트랜잭션으로 묶으면 제약 위반이 난
 * 시점에 세션이 롤백 전용이 돼 그 뒤를 확인할 수 없다. 대신 각 테스트 전후로 직접 정리한다.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:3306/facenack_test",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@ActiveProfiles("mysql-test")
class CommunityIntegrationTest {

    @Autowired
    private PostService postService;

    @Autowired
    private PostLikeService postLikeService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long writerId;
    private Long viewerId;
    private Long snackId;
    private Long postId;

    @BeforeEach
    void setUp() {
        postRepository.deleteAllInBatch();
        writerId = saveMember();
        viewerId = saveMember();
        snackId = saveSnack();
        postId = savePost(writerId).getId();
    }

    @AfterEach
    void tearDown() {
        postRepository.deleteAllInBatch();
        memberRepository.deleteAllById(List.of(writerId, viewerId));
        jdbcTemplate.update("DELETE FROM snack WHERE snack_id = ?", snackId);
    }

    // ------------------------------------------------------------------
    // 좋아요
    // ------------------------------------------------------------------

    /**
     * 같은 사람이 두 번 누르면 409 가 나가고, 좋아요 수는 1에 머물러야 한다.
     *
     * <p>이 테스트가 있는 이유. 처음에는 {@code ON DUPLICATE KEY UPDATE} 의 영향 행 수로 신규/중복을
     * 갈랐는데, Connector/J 가 기본값에서 중복에도 1을 돌려줘 좋아요 수가 계속 늘고 409 가 영영
     * 나가지 않았다. 지금은 UNIQUE 제약 위반 예외로 판단한다.
     */
    @Test
    void duplicateLikeReturnsConflictAndKeepsLikeCountAtOne() {
        PostLikeResponse first = postLikeService.like(postId, viewerId);
        assertThat(first.liked()).isTrue();
        assertThat(first.likeCount()).isEqualTo(1);

        assertThatThrownBy(() -> postLikeService.like(postId, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.ALREADY_LIKED);

        assertThat(likeCount()).isEqualTo(1);
        assertThat(postLikeRepository.existsByPostIdAndMemberId(postId, viewerId)).isTrue();
    }

    @Test
    void unlikeRemovesLikeAndDecreasesCount() {
        postLikeService.like(postId, viewerId);

        PostLikeResponse response = postLikeService.unlike(postId, viewerId);

        assertThat(response.liked()).isFalse();
        assertThat(response.likeCount()).isZero();
        assertThat(likeCount()).isZero();
        assertThat(postLikeRepository.existsByPostIdAndMemberId(postId, viewerId)).isFalse();
    }

    @Test
    void unlikeWithoutLikeReturnsNotFoundAndLeavesCountUntouched() {
        assertThatThrownBy(() -> postLikeService.unlike(postId, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.LIKE_NOT_FOUND);

        assertThat(likeCount()).isZero();
    }

    @Test
    void likeOnBlindedPostReturnsPostNotFound() {
        blindPost();

        assertThatThrownBy(() -> postLikeService.like(postId, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    // ------------------------------------------------------------------
    // 상세
    // ------------------------------------------------------------------

    @Test
    void detailOfBlindedPostReportsBlindedSeparatelyFromMissing() {
        blindPost();

        assertThatThrownBy(() -> postService.getPost(postId, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.POST_BLINDED);

        assertThatThrownBy(() -> postService.getPost(postId + 100_000, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void detailFillsWriterSnackAndLikedForLoggedInViewer() {
        postLikeService.like(postId, viewerId);

        PostDetailResponse detail = postService.getPost(postId, viewerId);

        assertThat(detail.postId()).isEqualTo(postId);
        assertThat(detail.writer().memberId()).isEqualTo(writerId);
        assertThat(detail.writer().nickname()).isNotBlank();
        assertThat(detail.snack().snackId()).isEqualTo(snackId);
        assertThat(detail.liked()).isTrue();
        assertThat(detail.likeCount()).isEqualTo(1);
        assertThat(detail.createdAt()).isNotNull();
    }

    @Test
    void detailMarksLikedFalseForAnonymousViewer() {
        postLikeService.like(postId, viewerId);

        PostDetailResponse detail = postService.getPost(postId, null);

        assertThat(detail.liked()).isFalse();
        assertThat(detail.likeCount()).isEqualTo(1);
    }

    // ------------------------------------------------------------------
    // 목록
    // ------------------------------------------------------------------

    @Test
    void listOrdersByLikeCountAndHidesBlindedPosts() {
        Long popularId = savePost(writerId).getId();
        postLikeService.like(popularId, viewerId);
        postLikeService.like(popularId, writerId);
        Long blindedId = savePost(writerId).getId();
        blindPost(blindedId);

        PostListResponse response = postService.getPosts(new PostListRequest("like", 0, 9), viewerId);

        assertThat(response.content()).extracting(summary -> summary.postId())
                .containsExactly(popularId, postId)
                .doesNotContain(blindedId);
        assertThat(response.totalElements()).isEqualTo(2);
        assertThat(response.hasNext()).isFalse();
        assertThat(response.content().getFirst().liked()).isTrue();
        assertThat(response.content().getLast().liked()).isFalse();
    }

    @Test
    void listPagesWithOffsetAndReportsHasNext() {
        savePost(writerId);
        savePost(writerId);

        PostListResponse firstPage = postService.getPosts(new PostListRequest("latest", 0, 2), null);
        assertThat(firstPage.content()).hasSize(2);
        assertThat(firstPage.totalElements()).isEqualTo(3);
        assertThat(firstPage.hasNext()).isTrue();

        PostListResponse secondPage = postService.getPosts(new PostListRequest("latest", 2, 2), null);
        assertThat(secondPage.content()).hasSize(1);
        assertThat(secondPage.hasNext()).isFalse();
        assertThat(secondPage.content().getFirst().liked()).isFalse();
    }

    // ------------------------------------------------------------------
    // 댓글
    // ------------------------------------------------------------------

    @Test
    void commentCreateAndDeleteKeepCommentCountInSync() {
        Long commentId = commentService.createComment(postId, viewerId, new CommentCreateRequest("맛있겠다")).commentId();
        assertThat(commentCount()).isEqualTo(1);

        CommentListResponse list = commentService.getComments(postId, viewerId);
        assertThat(list.totalCount()).isEqualTo(1);
        assertThat(list.comments().getFirst().isMine()).isTrue();
        assertThat(commentService.getComments(postId, writerId).comments().getFirst().isMine()).isFalse();

        commentService.deleteComment(commentId, viewerId);
        assertThat(commentCount()).isZero();
        assertThat(commentRepository.findById(commentId)).isEmpty();
    }

    @Test
    void deletingSomeoneElsesCommentIsForbidden() {
        Long commentId = commentService.createComment(postId, viewerId, new CommentCreateRequest("맛있겠다")).commentId();

        assertThatThrownBy(() -> commentService.deleteComment(commentId, writerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.COMMENT_FORBIDDEN);

        assertThat(commentCount()).isEqualTo(1);
    }

    /** 가려진 댓글은 가리는 시점에 이미 한 번 빠졌으므로, 지울 때 또 빼면 안 된다. */
    @Test
    void deletingBlindedCommentDoesNotDecreaseCountTwice() {
        Long commentId = commentService.createComment(postId, viewerId, new CommentCreateRequest("맛있겠다")).commentId();

        // 신고 누적으로 가려지는 상황. 신고 도메인이 할 일을 테스트가 대신한다.
        Comment comment = commentRepository.findById(commentId).orElseThrow();
        comment.blind();
        commentRepository.saveAndFlush(comment);
        jdbcTemplate.update("UPDATE post SET comment_count = comment_count - 1 WHERE post_id = ?", postId);
        assertThat(commentCount()).isZero();

        commentService.deleteComment(commentId, viewerId);

        assertThat(commentCount()).isZero();
    }

    @Test
    void commentsOnMissingPostReturnPostNotFound() {
        assertThatThrownBy(() -> commentService.getComments(postId + 100_000, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    // ------------------------------------------------------------------
    // 게시물 삭제
    // ------------------------------------------------------------------

    @Test
    void deletingPostRemovesItsCommentsAndLikes() {
        commentService.createComment(postId, viewerId, new CommentCreateRequest("맛있겠다"));
        postLikeService.like(postId, viewerId);

        postService.deletePost(postId, writerId);

        assertThat(postRepository.findById(postId)).isEmpty();
        assertThat(commentRepository.findPublicCommentsByPostId(postId)).isEmpty();
        assertThat(postLikeRepository.existsByPostIdAndMemberId(postId, viewerId)).isFalse();
    }

    @Test
    void deletingSomeoneElsesPostIsForbidden() {
        assertThatThrownBy(() -> postService.deletePost(postId, viewerId))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getBaseCode())
                .isEqualTo(ErrorCode.POST_FORBIDDEN);

        assertThat(postRepository.findById(postId)).isPresent();
    }

    /** 숨겨진 글도 작성자는 지울 수 있다. 10 에 숨긴 게시물 전용 화면이 있고 거기서도 삭제가 된다. */
    @Test
    void writerCanDeleteBlindedPost() {
        blindPost();

        postService.deletePost(postId, writerId);

        assertThat(postRepository.findById(postId)).isEmpty();
    }

    // ------------------------------------------------------------------

    private int likeCount() {
        return postRepository.findById(postId).orElseThrow().getLikeCount();
    }

    private int commentCount() {
        return postRepository.findById(postId).orElseThrow().getCommentCount();
    }

    private void blindPost() {
        blindPost(postId);
    }

    private void blindPost(Long targetId) {
        Post post = postRepository.findById(targetId).orElseThrow();
        post.blind();
        postRepository.saveAndFlush(post);
    }

    private Post savePost(Long memberId) {
        return postRepository.saveAndFlush(Post.builder()
                .memberId(memberId)
                .snackId(snackId)
                .generationId(System.nanoTime())
                .resultImageUrl("https://example.com/" + UUID.randomUUID() + ".png")
                .content("눈매가 닮았어요")
                .build());
    }

    private Long saveMember() {
        return memberRepository.saveAndFlush(
                new Member(random(), "$2a$10$" + random() + random() + random() + "abcdefghij", "리오" + random())
        ).getMemberId();
    }

    private Long saveSnack() {
        String name = "과자" + random();
        jdbcTemplate.update("INSERT INTO snack (name, base_url, description) VALUES (?, ?, ?)",
                name, "https://example.com/snack.png", "테스트용");
        return jdbcTemplate.queryForObject("SELECT snack_id FROM snack WHERE name = ?", Long.class, name);
    }

    private static String random() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
