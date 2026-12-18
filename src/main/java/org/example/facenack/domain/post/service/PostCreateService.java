package org.example.facenack.domain.post.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.generation.entity.Generation;
import org.example.facenack.domain.generation.entity.GenerationReason;
import org.example.facenack.domain.generation.repository.GenerationReasonRepository;
import org.example.facenack.domain.generation.repository.GenerationRepository;
import org.example.facenack.domain.post.dto.PostCreateResponse;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 게시글 작성 (명세 4-1, 와이어프레임 07).
 *
 * <p>이미지·과자·본문을 사용자에게 받지 않고 generation 에서 가져온다. 본문은 과자상이 뽑힌
 * 이유(generation_reason)를 합쳐 만든다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PostCreateService {

    /** post.content 가 VARCHAR(1000) 이다. */
    private static final int CONTENT_MAX_LENGTH = 1000;

    private final PostRepository postRepository;
    private final GenerationRepository generationRepository;
    private final GenerationReasonRepository generationReasonRepository;

    public PostCreateResponse create(Long generationId, Long memberId) {
        Generation generation = generationRepository.findById(generationId)
                .orElseThrow(() -> new CustomException(ErrorCode.GENERATION_NOT_FOUND));

        if (!generation.getMember().getMemberId().equals(memberId)) {
            throw new CustomException(ErrorCode.GENERATION_FORBIDDEN);
        }
        if (postRepository.existsByGenerationId(generationId)) {
            throw new CustomException(ErrorCode.ALREADY_POSTED);
        }

        Post post = Post.builder()
                .memberId(memberId)
                .snackId(generation.getSnack().getSnackId())
                .generationId(generationId)
                .resultImageUrl(generation.getResultImageUrl())
                .content(buildContent(generation))
                .build();

        try {
            // 위의 exists 검사와 INSERT 사이에 같은 결과로 또 들어올 수 있어, UNIQUE 제약으로 한 번 더 막는다.
            // saveAll 이 아니라 saveAndFlush 로 지금 INSERT 해야 여기서 예외를 잡을 수 있다.
            return new PostCreateResponse(postRepository.saveAndFlush(post).getId());
        } catch (DataIntegrityViolationException e) {
            throw new CustomException(ErrorCode.ALREADY_POSTED);
        }
    }

    /**
     * 본문을 만든다. 이유 하나가 "제목 줄 + 설명 줄"이고, 이유 사이는 빈 줄로 띄운다.
     *
     * <p>이유 개수는 AI 응답에 달려 있어(현재 최대 3개) 개수를 가정하지 않는다.
     * 이유가 하나도 없으면 본문이 비어 보이므로 과자의 순한맛 문구로 채운다.
     */
    private String buildContent(Generation generation) {
        List<GenerationReason> reasons = generationReasonRepository.findByGenerationId(generation.getGenerationId());
        String content = reasons.isEmpty()
                ? generation.getSnack().getMildMessage()
                : reasons.stream()
                        .map(reason -> reason.getTitle() + "\n" + reason.getDescription())
                        .collect(Collectors.joining("\n\n"));
        return content.length() <= CONTENT_MAX_LENGTH ? content : content.substring(0, CONTENT_MAX_LENGTH);
    }
}
