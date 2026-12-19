package org.example.facenack.domain.snack.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.generation.repository.GenerationRepository;
import org.example.facenack.domain.member.repository.MemberRepository;
import org.example.facenack.domain.snack.dto.SnackCollectionResponse;
import org.example.facenack.domain.snack.entity.Snack;
import org.example.facenack.domain.snack.entity.SnackGrade;
import org.example.facenack.domain.snack.repository.SnackRepository;
import org.example.facenack.global.code.ErrorCode;
import org.example.facenack.global.exception.CustomException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 과자 도감 조회.
 * 생성 결과의 1위 과자만 수집으로 친다 (게시글 작성 여부와 무관).
 * 같은 과자를 여러 번 받았으면 가장 최근 결과 이미지를 보여준다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SnackCollectionService {

    private final MemberRepository memberRepository;
    private final SnackRepository snackRepository;
    private final GenerationRepository generationRepository;

    public SnackCollectionResponse getSnackCollection(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new CustomException(ErrorCode.MEMBER_NOT_FOUND);
        }

        List<Snack> snacks = snackRepository.findAll(Sort.by("snackId"));

        // 최신순으로 받아서 과자마다 처음 나온 것(= 가장 최근 이미지)만 남긴다
        Map<Long, String> latestImageBySnackId = new HashMap<>();
        for (GenerationRepository.CollectedSnack collected : generationRepository.findCollectedSnacks(memberId)) {
            latestImageBySnackId.putIfAbsent(collected.getSnackId(), collected.getResultImageUrl());
        }

        List<SnackCollectionResponse.SnackItem> items = snacks.stream()
                .map(snack -> new SnackCollectionResponse.SnackItem(
                        snack.getSnackId(),
                        snack.getName(),
                        snack.getGrade(),
                        latestImageBySnackId.containsKey(snack.getSnackId()),
                        latestImageBySnackId.get(snack.getSnackId())
                ))
                .toList();

        int collectedCount = (int) items.stream().filter(SnackCollectionResponse.SnackItem::collected).count();
        int normalCount = (int) snacks.stream().filter(snack -> snack.getGrade() == SnackGrade.NORMAL).count();
        int rareCount = snacks.size() - normalCount; // RARE + BLANK

        return new SnackCollectionResponse(items, collectedCount, snacks.size(), normalCount, rareCount);
    }
}
