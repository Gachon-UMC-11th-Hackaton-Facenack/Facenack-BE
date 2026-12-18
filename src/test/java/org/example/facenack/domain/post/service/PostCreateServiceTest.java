package org.example.facenack.domain.post.service;

import org.example.facenack.domain.generation.entity.Generation;
import org.example.facenack.domain.generation.entity.GenerationReason;
import org.example.facenack.domain.generation.repository.GenerationReasonRepository;
import org.example.facenack.domain.generation.repository.GenerationRepository;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.post.entity.Post;
import org.example.facenack.domain.post.repository.PostRepository;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PostCreateServiceTest {

    private static final long GENERATION_ID = 10L;
    private static final long OWNER_ID = 42L;

    private PostRepository postRepository;
    private GenerationRepository generationRepository;
    private GenerationReasonRepository reasonRepository;
    private PostCreateService service;

    @BeforeEach
    void setUp() {
        postRepository = mock(PostRepository.class);
        generationRepository = mock(GenerationRepository.class);
        reasonRepository = mock(GenerationReasonRepository.class);
        service = new PostCreateService(postRepository, generationRepository, reasonRepository);
    }

    @Test
    void createsPostFromGeneration() {
        givenGeneration(OWNER_ID);
        givenReasons(reason("동그란 얼굴", "보기만 해도 기분 좋아지는 동글동글한 윤곽이에요."));
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(false);
        when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> {
            Post saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 5L);
            return saved;
        });

        assertThat(service.create(GENERATION_ID, OWNER_ID).postId()).isEqualTo(5L);

        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).saveAndFlush(captor.capture());
        Post post = captor.getValue();
        assertThat(post.getMemberId()).isEqualTo(OWNER_ID);
        assertThat(post.getGenerationId()).isEqualTo(GENERATION_ID);
        assertThat(post.getSnackId()).isEqualTo(1L);
        assertThat(post.getResultImageUrl()).isEqualTo("https://example.com/generations/abc.jpg");
    }

    /** 이유 하나는 "제목 줄 + 설명 줄", 이유 사이는 빈 줄. */
    @Test
    void joinsEveryReasonIntoContent() {
        givenGeneration(OWNER_ID);
        givenReasons(
                reason("동그란 얼굴", "동글동글한 윤곽이에요."),
                reason("웃는 눈매", "보고만 있어도 즐거워요."),
                reason("바삭한 분위기", "말투가 경쾌해요."));
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(false);
        when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(GENERATION_ID, OWNER_ID);

        assertThat(captureSaved().getContent()).isEqualTo("""
                동그란 얼굴
                동글동글한 윤곽이에요.

                웃는 눈매
                보고만 있어도 즐거워요.

                바삭한 분위기
                말투가 경쾌해요.""");
    }

    /** 이유가 하나도 없으면 본문이 비므로 과자 문구로 채운다. */
    @Test
    void fallsBackToSnackMessageWhenThereIsNoReason() {
        givenGeneration(OWNER_ID);
        givenReasons();
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(false);
        when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(GENERATION_ID, OWNER_ID);

        assertThat(captureSaved().getContent()).isEqualTo("바삭하고 고소한 새우깡상이에요.");
    }

    @Test
    void cutsContentAtColumnLimit() {
        givenGeneration(OWNER_ID);
        givenReasons(reason("제목", "가".repeat(1200)));
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(false);
        when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(GENERATION_ID, OWNER_ID);

        assertThat(captureSaved().getContent()).hasSize(1000);
    }

    @Test
    void rejectsUnknownGeneration() {
        when(generationRepository.findById(GENERATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(GENERATION_ID, OWNER_ID))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.GENERATION_NOT_FOUND);

        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsSomeoneElsesGeneration() {
        givenGeneration(7L);

        assertThatThrownBy(() -> service.create(GENERATION_ID, OWNER_ID))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.GENERATION_FORBIDDEN);

        verify(postRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsGenerationThatAlreadyHasPost() {
        givenGeneration(OWNER_ID);
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.create(GENERATION_ID, OWNER_ID))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.ALREADY_POSTED);

        verify(postRepository, never()).saveAndFlush(any());
    }

    /** exists 검사를 통과한 뒤 동시 요청이 먼저 저장하면 UNIQUE 제약에 걸린다. */
    @Test
    void mapsUniqueViolationToAlreadyPosted() {
        givenGeneration(OWNER_ID);
        givenReasons(reason("동그란 얼굴", "동글동글해요."));
        when(postRepository.existsByGenerationId(GENERATION_ID)).thenReturn(false);
        when(postRepository.saveAndFlush(any(Post.class)))
                .thenThrow(new DataIntegrityViolationException("uk_post_generation"));

        assertThatThrownBy(() -> service.create(GENERATION_ID, OWNER_ID))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.ALREADY_POSTED);
    }

    // ------------------------------------------------------------------

    private void givenGeneration(long ownerId) {
        Member member = mock(Member.class);
        when(member.getMemberId()).thenReturn(ownerId);
        Snack snack = mock(Snack.class);
        when(snack.getSnackId()).thenReturn(1L);
        Generation generation = mock(Generation.class);
        when(generation.getMember()).thenReturn(member);
        when(generation.getSnack()).thenReturn(snack);
        when(generation.getGenerationId()).thenReturn(GENERATION_ID);
        when(generation.getResultImageUrl()).thenReturn("https://example.com/generations/abc.jpg");
        when(snack.getMildMessage()).thenReturn("바삭하고 고소한 새우깡상이에요.");
        when(generationRepository.findById(GENERATION_ID)).thenReturn(Optional.of(generation));
    }

    private void givenReasons(GenerationReason... reasons) {
        when(reasonRepository.findByGenerationId(GENERATION_ID)).thenReturn(List.of(reasons));
    }

    private static GenerationReason reason(String title, String description) {
        GenerationReason reason = mock(GenerationReason.class);
        when(reason.getTitle()).thenReturn(title);
        when(reason.getDescription()).thenReturn(description);
        return reason;
    }

    private Post captureSaved() {
        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }
}
