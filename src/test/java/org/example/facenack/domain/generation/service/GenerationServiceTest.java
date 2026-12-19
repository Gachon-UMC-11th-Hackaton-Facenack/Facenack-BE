package org.example.facenack.domain.generation.service;

import org.example.facenack.domain.generation.dto.GenerationCreateResponse;
import org.example.facenack.domain.generation.entity.Generation;
import org.example.facenack.domain.generation.entity.GenerationRanking;
import org.example.facenack.domain.generation.entity.GenerationReason;
import org.example.facenack.domain.generation.repository.GenerationRankingRepository;
import org.example.facenack.domain.generation.repository.GenerationReasonRepository;
import org.example.facenack.domain.generation.repository.GenerationRepository;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.domain.snack.entity.SnackGrade;
import org.example.facenack.domain.snack.repository.SnackRepository;
import org.example.facenack.global.ai.GeminiClient;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.storage.ImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerationServiceTest {

    private static final Long MEMBER_ID = 7L;
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 12, 18, 12, 0);

    @Mock private SnackRepository snackRepository;
    @Mock private MemberRepository memberRepository;
    @Mock private GenerationRepository generationRepository;
    @Mock private GenerationRankingRepository rankingRepository;
    @Mock private GenerationReasonRepository reasonRepository;
    @Mock private GeminiClient ai;
    @Mock private ImageStorage imageStorage;
    @Mock private TransactionTemplate transactionTemplate;

    private GenerationService service;
    private byte[] photo;

    @BeforeEach
    void setUp() throws IOException {
        service = new GenerationService(snackRepository, memberRepository, generationRepository,
                rankingRepository, reasonRepository, ai, imageStorage, transactionTemplate);
        photo = jpeg();

        lenient().when(memberRepository.existsById(MEMBER_ID)).thenReturn(true);
        lenient().when(snackRepository.findAll()).thenReturn(List.of(
                snack(1L, "꼬깔콘", SnackGrade.NORMAL), snack(2L, "새우깡", SnackGrade.NORMAL),
                snack(3L, "하리보", SnackGrade.RARE), snack(4L, "꽝(질소)", SnackGrade.BLANK)));
        // 트랜잭션은 콜백을 그대로 실행
        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv ->
                inv.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        lenient().when(generationRepository.save(any())).thenAnswer(inv -> {
            Generation g = inv.getArgument(0);
            ReflectionTestUtils.setField(g, "generationId", 10L);
            ReflectionTestUtils.setField(g, "createdAt", CREATED_AT);
            return g;
        });
    }

    private static final List<GeminiClient.Reason> REASONS = List.of(
            new GeminiClient.Reason("t1", "d1"), new GeminiClient.Reason("t2", "d2"), new GeminiClient.Reason("t3", "d3"));

    private static GeminiClient.Pick pick(long id, int similarity) {
        return new GeminiClient.Pick(id, similarity);
    }

    @Test
    void respondsInAiOrderAndSavesImageOfTopSnack() throws Exception {
        when(ai.analyze(any(), anyList())).thenReturn(new GeminiClient.Analysis(true,
                List.of(pick(3L, 90), pick(1L, 70), pick(2L, 50)), REASONS));
        byte[] snackPhoto = {9, 9};
        when(imageStorage.read("/snacks/3.jpg")).thenReturn(snackPhoto);
        when(ai.generate(any(), eq(snackPhoto), eq("prompt-3"), anyInt())).thenReturn(jpeg());
        when(imageStorage.saveJpeg(any(), eq("generations"))).thenReturn("/images/generations/a.jpg");
        when(imageStorage.urlOf(anyString())).thenAnswer(inv -> "https://bucket" + inv.getArgument(0));

        GenerationCreateResponse res = service.create(MEMBER_ID, photo);

        assertThat(res.generationId()).isEqualTo(10L);
        assertThat(res.snack().snackId()).isEqualTo(3L);
        assertThat(res.snack().imageUrl()).isEqualTo("https://bucket/snacks/3.jpg");
        assertThat(res.snack().snackGrade()).isEqualTo("RARE");
        assertThat(res.rankings()).extracting(GenerationCreateResponse.Ranking::snackId).containsExactly(3L, 1L, 2L);
        assertThat(res.rankings()).extracting(GenerationCreateResponse.Ranking::similarity).containsExactly(90, 70, 50);
        assertThat(res.rankings()).extracting(GenerationCreateResponse.Ranking::packageImageUrl).containsExactly(
                "https://bucket/snacks/packages/3.png", "https://bucket/snacks/packages/1.png",
                "https://bucket/snacks/packages/2.png");
        assertThat(res.reasons()).extracting(GenerationCreateResponse.Reason::title).containsExactly("t1", "t2", "t3");
        assertThat(res.messages().mild()).isEqualTo("mild-3");
        assertThat(res.resultImageUrl()).isEqualTo("/images/generations/a.jpg");
        assertThat(res.createdAt()).isEqualTo(CREATED_AT);

        verify(memberRepository).getReferenceById(MEMBER_ID);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GenerationRanking>> rankings = ArgumentCaptor.forClass(List.class);
        verify(rankingRepository).saveAll(rankings.capture());
        assertThat(rankings.getValue()).extracting(GenerationRanking::getRanking).containsExactly(1, 2, 3);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GenerationReason>> reasons = ArgumentCaptor.forClass(List.class);
        verify(reasonRepository).saveAll(reasons.capture());
        assertThat(reasons.getValue()).extracting(GenerationReason::getTitle).containsExactly("t1", "t2", "t3");
    }

    @Test
    void blankRankingUsesSnackPhotoAsPackageImage() throws Exception {
        when(ai.analyze(any(), anyList())).thenReturn(new GeminiClient.Analysis(true,
                List.of(pick(1L, 90), pick(4L, 70)), REASONS));
        when(imageStorage.read("/snacks/1.jpg")).thenReturn(new byte[]{9});
        when(ai.generate(any(), any(), any(), anyInt())).thenReturn(jpeg());
        when(imageStorage.saveJpeg(any(), eq("generations"))).thenReturn("/images/generations/b.jpg");
        when(imageStorage.urlOf(anyString())).thenAnswer(inv -> "https://bucket" + inv.getArgument(0));

        GenerationCreateResponse res = service.create(MEMBER_ID, photo);

        assertThat(res.snack().imageUrl()).isEqualTo("https://bucket/snacks/1.jpg");
        assertThat(res.rankings()).extracting(GenerationCreateResponse.Ranking::packageImageUrl).containsExactly(
                "https://bucket/snacks/packages/1.png", "https://bucket/snacks/4.jpg");
    }

    @Test
    void dropsUnknownAndDuplicateIdsAndClampsSimilarity() {
        Map<Long, Snack> snacks = Map.of(1L, snack(1L, "a", SnackGrade.NORMAL),
                2L, snack(2L, "b", SnackGrade.NORMAL), 3L, snack(3L, "c", SnackGrade.NORMAL));
        var analysis = new GeminiClient.Analysis(true,
                List.of(pick(1L, 120), pick(99L, 80), pick(1L, 70), pick(2L, -5), pick(3L, 40)), REASONS);

        assertThat(GenerationService.validRankings(analysis, snacks))
                .containsExactly(pick(1L, 100), pick(2L, 0), pick(3L, 40));
    }

    @Test
    void failsWithGen500WhenTopPickIsUnknown() throws Exception {
        when(ai.analyze(any(), anyList())).thenReturn(new GeminiClient.Analysis(true,
                List.of(pick(99L, 90), pick(1L, 70)), REASONS));

        assertThatThrownBy(() -> service.create(MEMBER_ID, photo))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.IMAGE_GENERATION_FAILED);
        verify(ai, never()).generate(any(), any(), any(), anyInt());
        verify(generationRepository, never()).save(any());
    }

    @Test
    void failsWithGen400WhenNoFaceDetected() throws Exception {
        when(ai.analyze(any(), anyList())).thenReturn(new GeminiClient.Analysis(false, List.of(), List.of()));

        assertThatThrownBy(() -> service.create(MEMBER_ID, photo))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.FACE_NOT_DETECTED);
        verify(ai, never()).generate(any(), any(), any(), anyInt());
    }

    @Test
    void failsWithMember404WhenMemberDoesNotExist() {
        when(memberRepository.existsById(MEMBER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.create(MEMBER_ID, photo))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    void rejectsAnonymousWithCommon401WithoutCallingAi() throws Exception {
        assertThatThrownBy(() -> service.create(null, photo))
                .isInstanceOf(CustomException.class)
                .extracting("baseCode").isEqualTo(ErrorCode.UNAUTHORIZED);
        verify(ai, never()).analyze(any(), anyList());
        verify(ai, never()).generate(any(), any(), any(), anyInt());
    }

    @Test
    void samePhotoGivesSameSeed() {
        assertThat(GenerationService.photoSeed(photo)).isEqualTo(GenerationService.photoSeed(photo.clone()));
        assertThat(GenerationService.photoSeed(photo)).isNotNegative();
    }

    private static byte[] jpeg() throws IOException {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }

    private static Snack snack(long id, String name, SnackGrade grade) {
        Snack s = new Snack(name, "rule-" + id, "prompt-" + id, "/snacks/" + id + ".jpg", "mild-" + id, "spicy-" + id, grade);
        ReflectionTestUtils.setField(s, "snackId", id);
        // 운영 데이터와 같은 규칙: 꽝은 봉투 사진 = 과자 사진
        ReflectionTestUtils.setField(s, "packageImageUrl",
                grade == SnackGrade.BLANK ? "/snacks/" + id + ".jpg" : "/snacks/packages/" + id + ".png");
        return s;
    }
}
