package org.example.facenack.domain.snack.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.example.facenack.global.entity.BaseEntity;

@Entity
@Table(name = "snack", uniqueConstraints = {
        @UniqueConstraint(name = "uk_snack_name", columnNames = "name")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Snack extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "snack_id")
    private Long snackId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    /** 과자상 판단 기준. AI가 얼굴 분석할 때 쓴다 */
    @Column(name = "match_rule", nullable = false, columnDefinition = "TEXT")
    private String matchRule;

    /** 이미지 생성용 프롬프트 (서버 내부용, 응답에 포함하지 않음) */
    @Column(name = "snack_prompt", nullable = false, columnDefinition = "TEXT")
    private String snackPrompt;

    @Column(name = "snack_image_url", nullable = false, length = 255)
    private String snackImageUrl;

    /**
     * 과자 봉투 사진 경로 (예: /snacks/packages/ace.png). 꽝은 봉투가 없어 snackImageUrl 과 같다.
     * 운영 DB 는 NOT NULL(V8). 엔티티는 null 허용으로 두고 없으면 snackImageUrl 로 대신한다.
     */
    @Column(name = "package_image_url", length = 255)
    private String packageImageUrl;

    /** 순한맛 문구 */
    @Column(name = "mild_message", nullable = false, columnDefinition = "TEXT")
    private String mildMessage;

    /** 매운맛 문구 */
    @Column(name = "spicy_message", nullable = false, columnDefinition = "TEXT")
    private String spicyMessage;

    /** 등급 (일반 / 레어 / 꽝) */
    @Enumerated(EnumType.STRING)
    @Column(name = "grade", nullable = false, length = 20)
    private SnackGrade grade;

    public Snack(String name, String matchRule, String snackPrompt, String snackImageUrl,
                 String mildMessage, String spicyMessage, SnackGrade grade) {
        this.name = name;
        this.matchRule = matchRule;
        this.snackPrompt = snackPrompt;
        this.snackImageUrl = snackImageUrl;
        this.mildMessage = mildMessage;
        this.spicyMessage = spicyMessage;
        this.grade = grade;
    }

    /** 봉투 사진 경로. 값이 없으면(테스트 데이터 등) 과자 사진 경로를 쓴다. */
    public String packageImagePath() {
        return packageImageUrl != null ? packageImageUrl : snackImageUrl;
    }
}
