package org.example.facenack.domain.like.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.like.dto.PostLikeResponse;
import org.example.facenack.domain.like.repository.PostLikeRepository;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.post.service.PostService;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 게시물 좋아요 등록·취소 (명세 6-1, 6-2).
 *
 * <p>좋아요 수는 엔티티 값을 바꿔 저장하지 않고 {@code UPDATE ... SET like_count = like_count ± 1}
 * 로만 움직인다. 두 요청이 같은 값을 읽은 뒤 각자 저장하면 한 번이 사라지기 때문이다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostLikeService {

    private final PostLikeRepository postLikeRepository;
    private final PostRepository postRepository;
    private final PostService postService;

    /**
     * 좋아요를 누른다. 이미 누른 상태면 LIKE409.
     *
     * <p>"먼저 조회해서 없으면 INSERT" 는 쓰지 않는다. 하트를 빠르게 두 번 누르면 두 요청이 모두
     * "아직 없음"을 보고 INSERT 를 시도하기 때문이다. 중복 판정은 DB 의 UNIQUE 제약
     * ({@code uk_post_like_post_member}) 에 맡기고, 거기서 올라온 예외를 409 로 바꾼다.
     */
    @Transactional
    public PostLikeResponse like(Long postId, Long memberId) {
        postService.validatePublicPost(postId);
        try {
            postLikeRepository.insertLike(postId, memberId);
        } catch (DataIntegrityViolationException e) {
            throw new CustomException(ErrorCode.ALREADY_LIKED);
        }
        postRepository.increaseLikeCount(postId);
        return new PostLikeResponse(true, currentLikeCount(postId));
    }

    /**
     * 좋아요를 취소한다. 누른 적이 없으면 LIKE404.
     *
     * <p>지워진 행이 있을 때만 좋아요 수를 내린다. DELETE 의 반환값은 접속 옵션과 무관하게
     * 실제로 지운 행 수라, 등록과 달리 이 값으로 판단해도 된다.
     */
    @Transactional
    public PostLikeResponse unlike(Long postId, Long memberId) {
        postService.validatePublicPost(postId);
        if (postLikeRepository.deleteLike(postId, memberId) == 0) {
            throw new CustomException(ErrorCode.LIKE_NOT_FOUND);
        }
        postRepository.decreaseLikeCount(postId);
        return new PostLikeResponse(false, currentLikeCount(postId));
    }

    /** 증감이 끝난 뒤의 값을 DB 에서 다시 읽는다. 화면에 뿌릴 숫자를 서버가 확정해 준다. */
    private int currentLikeCount(Long postId) {
        return postRepository.findLikeCountById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
    }
}
