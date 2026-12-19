package org.example.facenack.domain.generation.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.facenack.domain.generation.dto.GenerationCreateResponse;
import org.example.facenack.domain.generation.entity.Generation;
import org.example.facenack.domain.generation.entity.GenerationRanking;
import org.example.facenack.domain.generation.entity.GenerationReason;
import org.example.facenack.domain.generation.repository.GenerationRankingRepository;
import org.example.facenack.domain.generation.repository.GenerationReasonRepository;
import org.example.facenack.domain.generation.repository.GenerationRepository;
import org.example.facenack.domain.member.entity.Member;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.domain.snack.repository.SnackRepository;
import org.example.facenack.global.ai.GeminiClient;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.example.facenack.global.storage.ImageStorage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 사진 1장 -> AI가 match_rule 기준으로 닮은 과자 1~3위 + 1위 이유 -> 1위 과자로 합성 이미지 생성 -> 저장.
 * 순위는 AI가 정한 순서를 그대로 쓴다. 원본 사진은 저장하지 않는다.
 * AI 호출(수십 초) 동안 DB 연결을 잡지 않도록 저장만 짧은 트랜잭션으로 묶는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GenerationService {

    private static final int MAX_RANK = 3;
    private static final String RESULT_DIR = "generations";

    private final SnackRepository snackRepository;
    private final MemberRepository memberRepository;
    private final GenerationRepository generationRepository;
    private final GenerationRankingRepository rankingRepository;
    private final GenerationReasonRepository reasonRepository;
    private final GeminiClient ai;
    private final ImageStorage imageStorage;
    private final TransactionTemplate transactionTemplate;

    /**
     * @param memberId 토큰에서 꺼낸 회원 식별자. 로그인한 사용자만 생성할 수 있어 null 이면 COMMON401.
     *                 (보안 설정에서도 토큰 없는 요청은 막지만, 서비스에서도 한 번 더 확인한다)
     */
    public GenerationCreateResponse create(Long memberId, byte[] photo) {
        if (memberId == null) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }
        checkReadableImage(photo);
        if (!memberRepository.existsById(memberId)) {
            throw new CustomException(ErrorCode.MEMBER_NOT_FOUND);
        }
        Map<Long, Snack> snacks = snackRepository.findAll().stream()
                .collect(Collectors.toMap(Snack::getSnackId, Function.identity()));
        if (snacks.isEmpty()) {
            throw new CustomException(ErrorCode.SNACK_NOT_FOUND);
        }

        // 1단계: 얼굴 분석 -> 1~3위 + 1위 이유
        GeminiClient.Analysis analysis = analyze(photo, snacks);
        if (!analysis.faceDetected()) {
            throw new CustomException(ErrorCode.FACE_NOT_DETECTED);
        }
        List<GeminiClient.Pick> ranked = validRankings(analysis, snacks);
        if (ranked.isEmpty()) {
            log.warn("AI 응답의 1위 과자를 쓸 수 없음: {}", analysis);
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        }
        Snack first = snacks.get(ranked.get(0).snackId());

        // 2단계: 1위 과자로 합성 (같은 사진이면 같은 seed) -> 저장소에 올림
        byte[] result = generate(photo, first, photoSeed(photo));
        String resultImageUrl = store(result);

        // 3단계: 결과 저장 (짧은 트랜잭션)
        List<GeminiClient.Reason> reasons = analysis.reasons().stream().limit(MAX_RANK).toList();
        Generation generation = transactionTemplate.execute(status ->
                save(memberId, first, resultImageUrl, ranked, snacks, reasons));

        return new GenerationCreateResponse(
                generation.getGenerationId(),
                new GenerationCreateResponse.SnackInfo(first.getSnackId(), first.getName(),
                        imageStorage.urlOf(first.getSnackImageUrl()), first.getGrade().name()),
                toRankingResponse(ranked, snacks),
                reasons.stream().map(r -> new GenerationCreateResponse.Reason(r.title(), r.description())).toList(),
                new GenerationCreateResponse.Messages(first.getMildMessage(), first.getSpicyMessage()),
                resultImageUrl,
                generation.getCreatedAt()
        );
    }

    private Generation save(Long memberId, Snack first, String resultImageUrl, List<GeminiClient.Pick> ranked,
                            Map<Long, Snack> snacks, List<GeminiClient.Reason> reasons) {
        Member member = memberRepository.getReferenceById(memberId);
        Generation generation = generationRepository.save(new Generation(member, first, resultImageUrl));
        List<GenerationRanking> rankings = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            GeminiClient.Pick p = ranked.get(i);
            rankings.add(new GenerationRanking(generation, snacks.get(p.snackId()), i + 1, p.similarity()));
        }
        rankingRepository.saveAll(rankings);
        reasonRepository.saveAll(reasons.stream()
                .map(r -> new GenerationReason(generation, r.title(), r.description()))
                .toList());
        return generation;
    }

    /**
     * AI가 정한 순서를 그대로 두고, 목록에 없는 id와 중복 id만 뺀다. 유사도는 0~100으로 자른다.
     * 이유가 1위 기준이라 AI의 1위가 쓸 수 없는 값이면 빈 목록을 돌려준다.
     */
    static List<GeminiClient.Pick> validRankings(GeminiClient.Analysis analysis, Map<Long, Snack> snacks) {
        List<GeminiClient.Pick> picks = analysis.rankings();
        if (picks.isEmpty() || !snacks.containsKey(picks.get(0).snackId())) {
            return List.of();
        }
        Set<Long> seen = new HashSet<>();
        List<GeminiClient.Pick> valid = new ArrayList<>();
        for (GeminiClient.Pick p : picks) {
            if (valid.size() == MAX_RANK) break;
            if (snacks.containsKey(p.snackId()) && seen.add(p.snackId())) {
                valid.add(new GeminiClient.Pick(p.snackId(), Math.max(0, Math.min(100, p.similarity()))));
            }
        }
        return valid;
    }

    private List<GenerationCreateResponse.Ranking> toRankingResponse(List<GeminiClient.Pick> ranked,
                                                                     Map<Long, Snack> snacks) {
        List<GenerationCreateResponse.Ranking> rankings = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            GeminiClient.Pick p = ranked.get(i);
            Snack snack = snacks.get(p.snackId());
            rankings.add(new GenerationCreateResponse.Ranking(i + 1, p.snackId(), snack.getName(), p.similarity(),
                    imageStorage.urlOf(snack.packageImagePath())));
        }
        return rankings;
    }

    private GeminiClient.Analysis analyze(byte[] photo, Map<Long, Snack> snacks) {
        List<GeminiClient.Candidate> candidates = snacks.values().stream()
                .map(s -> new GeminiClient.Candidate(s.getSnackId(), s.getName(), s.getMatchRule()))
                .toList();
        try {
            return ai.analyze(photo, candidates);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        } catch (Exception e) {
            log.warn("얼굴 분석 실패", e);
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        }
    }

    private byte[] generate(byte[] photo, Snack snack, int seed) {
        try {
            return ai.generate(photo, snackImage(snack), snack.getSnackPrompt(), seed);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        } catch (IOException e) {
            log.warn("이미지 생성 실패", e);
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        }
    }

    /** 생성 결과(png일 수도 있음)를 JPEG로 바꿔 저장소에 올리고 URL을 돌려준다. */
    private String store(byte[] image) {
        try {
            return imageStorage.saveJpeg(toJpeg(image), RESULT_DIR);
        } catch (IOException e) {
            log.warn("생성 이미지 저장 실패", e);
            throw new CustomException(ErrorCode.IMAGE_GENERATION_FAILED);
        }
    }

    static byte[] toJpeg(byte[] image) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(image));
        if (src == null) throw new IOException("생성 결과를 이미지로 읽을 수 없음");
        BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = rgb.createGraphics();
        g.drawImage(src, 0, 0, Color.WHITE, null);
        g.dispose();
        var out = new ByteArrayOutputStream();
        ImageIO.write(rgb, "jpg", out);
        return out.toByteArray();
    }

    /** 같은 사진이면 같은 seed (이미지 생성 결과를 비슷하게 유지). */
    static int photoSeed(byte[] photo) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(photo);
            return ByteBuffer.wrap(hash).getInt() & Integer.MAX_VALUE;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 과자 사진을 읽는다 (AI 입력용). 못 읽으면 null 이고, 그래도 과자 프롬프트만으로 생성은 진행한다.
     * snack_image_url 은 경로(/snacks/xxx.jpg)라 로컬은 resources/static, 운영은 S3에서 읽는다.
     */
    private byte[] snackImage(Snack snack) {
        try {
            return imageStorage.read(snack.getSnackImageUrl());
        } catch (IOException | IllegalArgumentException e) {
            log.warn("과자 사진 읽기 실패: {}", snack.getSnackImageUrl(), e);
            return null;
        }
    }

    private void checkReadableImage(byte[] photo) {
        try {
            if (photo.length == 0 || ImageIO.read(new ByteArrayInputStream(photo)) == null) {
                throw new CustomException(ErrorCode.BAD_REQUEST);
            }
        } catch (IOException e) {
            throw new CustomException(ErrorCode.BAD_REQUEST);
        }
    }
}
