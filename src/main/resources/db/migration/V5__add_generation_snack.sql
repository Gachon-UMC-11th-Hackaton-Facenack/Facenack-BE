-- =====================================================================
-- V5: 이미지 생성 · 과자 도메인 스키마 (snack, generation, generation_ranking, generation_reason)
--
-- 담당  : 이미지 생성
-- 범위  : snack 변경, generation 관련 테이블 생성, post → generation FK 추가, 과자 초기 데이터
-- 기준  : ERD (2026-12-18)
--
-- [컬럼 설명]
--   · snack.match_rule       : AI 가 과자상을 판단하는 기준 ("사진 특징")
--   · snack.grade            : 과자 등급 (NORMAL 일반 / RARE 레어 / BLANK 꽝)
--   · generation_ranking.snack_id : 2·3위가 어느 과자인지 저장 (API rankings[].snackId)
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. snack
-- ---------------------------------------------------------------------
-- V1 의 base_url, description 을 ERD 컬럼으로 교체합니다.
-- 운영 snack 테이블은 비어 있어 NOT NULL 컬럼을 바로 추가해도 안전합니다.
ALTER TABLE snack
    DROP COLUMN base_url,
    DROP COLUMN description,
    ADD COLUMN match_rule      TEXT         NOT NULL COMMENT '과자상 판단 기준 (사진 특징)' AFTER name,
    ADD COLUMN snack_prompt    TEXT         NOT NULL COMMENT '과자별 이미지 생성 요구사항' AFTER match_rule,
    ADD COLUMN snack_image_url VARCHAR(255) NOT NULL COMMENT '과자 사진 URL' AFTER snack_prompt,
    ADD COLUMN mild_message    TEXT         NOT NULL COMMENT '순한맛 문구' AFTER snack_image_url,
    ADD COLUMN spicy_message   TEXT         NOT NULL COMMENT '매운맛 문구' AFTER mild_message,
    ADD COLUMN grade           VARCHAR(20)  NOT NULL COMMENT 'NORMAL / RARE / BLANK' AFTER spicy_message;


-- ---------------------------------------------------------------------
-- 2. generation (생성 결과, 원본 얼굴 사진은 저장하지 않음)
-- ---------------------------------------------------------------------
CREATE TABLE generation (
                            generation_id    BIGINT       NOT NULL AUTO_INCREMENT,
                            member_id        BIGINT       NOT NULL,
                            snack_id         BIGINT       NOT NULL COMMENT '1위 과자',
                            result_image_url VARCHAR(500) NOT NULL COMMENT 'AI 합성 이미지 URL',
                            created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                            updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                            PRIMARY KEY (generation_id),
                            CONSTRAINT fk_generation_member FOREIGN KEY (member_id) REFERENCES member (member_id),
                            CONSTRAINT fk_generation_snack FOREIGN KEY (snack_id) REFERENCES snack (snack_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- ---------------------------------------------------------------------
-- 3. generation_ranking (닮은 과자 1~3위)
-- ---------------------------------------------------------------------
CREATE TABLE generation_ranking (
                                    generation_ranking_id BIGINT      NOT NULL AUTO_INCREMENT,
                                    generation_id         BIGINT      NOT NULL,
                                    snack_id              BIGINT      NOT NULL COMMENT '순위의 과자',
                                    ranking               INT         NOT NULL COMMENT '1~3',
                                    similarity            INT         NOT NULL COMMENT '유사도 (%)',
                                    created_at            DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                    updated_at            DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                                    PRIMARY KEY (generation_ranking_id),
                                    CONSTRAINT uk_generation_ranking_generation_ranking UNIQUE (generation_id, ranking),
                                    CONSTRAINT fk_generation_ranking_generation FOREIGN KEY (generation_id) REFERENCES generation (generation_id) ON DELETE CASCADE,
                                    CONSTRAINT fk_generation_ranking_snack FOREIGN KEY (snack_id) REFERENCES snack (snack_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- ---------------------------------------------------------------------
-- 4. generation_reason (과자상이 뽑힌 이유, 생성 1건당 3개)
-- ---------------------------------------------------------------------
CREATE TABLE generation_reason (
                                   generation_reason_id BIGINT       NOT NULL AUTO_INCREMENT,
                                   generation_id        BIGINT       NOT NULL,
                                   title                VARCHAR(255) NOT NULL,
                                   description          TEXT         NOT NULL,
                                   created_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                                   updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                                   PRIMARY KEY (generation_reason_id),
                                   CONSTRAINT fk_generation_reason_generation FOREIGN KEY (generation_id) REFERENCES generation (generation_id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;


-- ---------------------------------------------------------------------
-- 5. post → generation FK (V3 의 TODO)
-- ---------------------------------------------------------------------
-- 주의: post 에 행이 있으면 generation_id 가 실제 generation 을 가리키지 않아 실패합니다.
--       운영 전 단계라 post 는 0건이어야 합니다.
ALTER TABLE post
    ADD CONSTRAINT fk_post_generation FOREIGN KEY (generation_id) REFERENCES generation (generation_id);


-- ---------------------------------------------------------------------
-- 6. 과자 초기 데이터 (일반 26 / 레어 9 / 꽝 1)
--    출처: 과자별 프롬포트 문서. 순한맛·매운맛 문구는 임시 문구입니다.
--    로컬은 db/local/snack-data.sql 에 같은 데이터가 있습니다.
-- ---------------------------------------------------------------------
INSERT INTO snack (name, match_rule, snack_prompt, snack_image_url, mild_message, spicy_message, grade, created_at, updated_at)
VALUES
-- 01. 꼬깔콘 (NORMAL)
('꼬깔콘',
 '날렵하고 뾰족한 턱 끝, 가늘고 작은 눈. 눈꼬리가 올라가 있고 눈썹에 각이 있으며 입술이 얇은 얼굴. 까칠한 분위기.',
 '사진 속 사람의 얼굴을 고깔 모양 옥수수 과자의 아래쪽 넓은 면에 합성해줘. 미간을 살짝 찌푸리고 눈을 가늘게 뜬 모습으로 만들어줘.',
 '/snacks/kkokkalcorn.jpg',
 '날렵한 턱선에 시크한 눈매, 도도한 매력의 꼬깔콘상이에요.',
 '말 걸면 찔릴 것 같은 얼굴. 손가락에 끼워져도 미간은 안 펴져요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 02. 콘칩 (NORMAL)
('콘칩',
 '얼굴형과 이목구비의 크기가 평균적이고 뚜렷하게 튀는 특징이 적은 얼굴. 눈꼬리가 살짝 처져 있거나 입술을 미세하게 내밀고 있는 인상. 무난하면서도 어딘가 찡찡댈 것 같은 분위기.',
 '사진 속 사람의 얼굴을 넓적한 옥수수 칩의 정면에 합성해줘. 과자의 거친 표면과 옥수수 알갱이 질감을 유지해줘. 눈썹 안쪽을 살짝 올리고 입술을 조금 내밀어 사소한 일로 투덜거리는 듯한 표정으로 만들어줘.',
 '/snacks/cornchip.jpg',
 '어디에나 잘 어울리는 무난한 매력, 질리지 않는 콘칩상이에요.',
 '특징은 없는데 투정은 많은 얼굴. 오늘도 뭔가 서운하죠?',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 03. 나쵸 (NORMAL)
('나쵸',
 '뾰족하고 각진 턱과 뚜렷한 광대, 가로로 길고 올라간 눈꼬리, 각진 눈썹. 직선적인 얼굴 윤곽과 차가운 눈매가 특징인 도도하고 깐깐한 분위기.',
 '사진 속 사람의 얼굴을 세모난 옥수수 칩의 넓적한 정면에 합성해줘. 세 개의 꼭짓점과 질감이 잘 보이도록 해줘. 턱을 살짝 들고 상대방을 내려다보는 듯한 새침하고 도도한 표정으로 만들어줘.',
 '/snacks/nacho.jpg',
 '선이 또렷하고 세련된 분위기, 도도한 나쵸상이에요.',
 '치즈 소스 없인 상대 안 해줄 것 같은 깐깐함, 각도부터 날카로워요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 04. 새우깡 (NORMAL)
('새우깡',
 '긴 얼굴형과 긴 중안부, 길게 발달한 콧대와 코끝. 가느다란 눈매와 뚜렷한 광대, 얇은 입술. 바닷가 아저씨나 갈매기를 연상시키는 분위기.',
 '사진 속 사람의 얼굴을 길쭉하게 휜 새우맛 과자에 합성해줘. 새우깡 특유의 가로 줄무늬를 살려줘.',
 '/snacks/saeukkang.jpg',
 '길쭉한 콧대가 멋스러운, 손이 가요 손이 가는 새우깡상이에요.',
 '바닷가에 서 있으면 갈매기가 먼저 알아보고 날아올 얼굴!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 05. 맛동산 (NORMAL)
('맛동산',
 '넓은 코와 턱, 비교적 넓은 이목구비 간격, 굴곡이 뚜렷한 얼굴 윤곽. 피부의 유분기나 작은 점, 잡티가 눈에 띄는 얼굴. 투박하고 구수한 분위기.',
 '사진 속 사람의 얼굴을 울퉁불퉁한 맛동산 과자의 넓은 부분에 합성해줘. 잘게 부서진 땅콩 조각이 얼굴 주변과 양 볼에 잡티처럼 군데군데 붙어 있게 해줘. 과자의 시럽 코팅과 어울리도록 이마와 코, 양 볼에 유분기가 돌아 번들거리게 해줘.',
 '/snacks/matdongsan.jpg',
 '구수하고 정감 가는 매력, 볼수록 끌리는 맛동산상이에요.',
 '땅콩 부스러기까지 얼굴에 붙어 있을 것 같은 투박함, 그게 매력이죠!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 06. 치토스 (NORMAL)
('치토스',
 '날렵한 턱선, 올라간 눈꼬리, 좌우 높이가 다른 눈썹. 한쪽 입꼬리만 올라가 있거나 비대칭적인 미소를 짓고 있는 얼굴. 능글맞고 장난기 있는 분위기.',
 '사진 속 사람의 얼굴을 꼬불꼬불한 치즈 스낵에 합성해줘. 과자 표면의 치즈 가루가 얼굴 가장자리에 살짝 묻어 있도록 해줘. 한쪽 눈썹과 입꼬리를 살짝 올려 상대방을 약 올리듯 씨익 웃는 표정으로 만들어줘.',
 '/snacks/cheetos.jpg',
 '장난기 가득한 미소가 매력적인 치토스상이에요.',
 '언젠가 먹고 말 거야… 남 약 올리는 게 취미인 얼굴!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 07. 포카칩 (NORMAL)
('포카칩',
 '균형 잡힌 얼굴형과 고르게 배치된 이목구비, 시원하게 큰 입과 자연스럽게 올라간 입꼬리. 눈매가 또렷하고 전체적으로 깔끔하고 멀끔한 호감형 분위기.',
 '사진 속 사람의 얼굴을 얇고 둥근 감자칩의 넓은 면에 합성해줘. 감자칩의 중앙이 안쪽으로 살짝 들어간 자연스러운 굴곡과 은은한 기름 광택을 살려줘.',
 '/snacks/pokachip.jpg',
 '깔끔하고 호감 가는 인상, 누구나 좋아하는 포카칩상이에요.',
 '너무 멀끔해서 오히려 반전이 없는 얼굴. 기름기만 조금 빼면 완벽!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 08. 에이스 (NORMAL)
('에이스',
 '얼굴의 가로세로 비율과 이목구비의 배치가 균형 잡혀 있는 얼굴. 조금 넓은 턱과 반듯한 눈썹, 정돈된 입매. 단정하고 야무진 모범생 분위기.',
 '사진 속 사람의 얼굴을 네모난 크래커의 정중앙에 반듯하게 합성해줘. 크래커의 구멍 자국과 테두리가 얼굴 주변에 고르게 남아 있게 해줘. 정면을 똑바로 바라보고 입을 야무지게 다문 채 증명사진을 찍는 듯한 표정으로 만들어줘.',
 '/snacks/ace.jpg',
 '단정하고 반듯한 인상, 믿음직한 에이스상이에요.',
 '증명사진 찍을 때만 진심인 모범생 얼굴. 커피에 찍어 먹고 싶어요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 09. 고소미 (NORMAL)
('고소미',
 '작은 눈과 작은 입, 얇은 눈썹, 표정 변화가 적은 얼굴. 입을 다문 무표정이 자연스럽고 차분하면서도 어딘가 올드한 분위기.',
 '사진 속 사람의 얼굴을 직사각형 크래커의 중앙에 합성해줘. 참깨가 얼굴 주변과 양 볼에 몇 개씩 붙어 있도록 해줘. 입을 다물고 정면을 바라보는 무표정에 옛날 졸업사진을 찍는 듯한 진지하고 촌스러운 분위기를 살짝 더해줘.',
 '/snacks/gosomi.jpg',
 '차분하고 담백한 매력, 은근히 고소한 고소미상이에요.',
 '졸업사진이 그대로 30년째 유지되는 얼굴. 참깨처럼 촌스러워요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 10. 쿠크다스 (NORMAL)
('쿠크다스',
 '가느다란 얼굴형과 날렵한 턱, 얇은 눈썹과 처진 눈꼬리. 입술이 얇고 무표정일 때도 조금 슬퍼 보이는 인상. 금방이라도 상처받을 것 같은 여리여리한 분위기.',
 '사진 속 사람의 얼굴을 얇은 직사각형 쿠키의 넓은 면에 합성해줘. 쿠키 모서리가 조금 부서져 있고 얼굴 주변의 과자에 미세한 금이 가 있도록 해줘. 눈썹 안쪽을 살짝 올리고 눈에 물기가 조금 맺혀 사소한 말에도 상처받은 듯한 울상으로 만들어줘.',
 '/snacks/couquedasse.jpg',
 '섬세하고 여리여리한 분위기, 감성 가득 쿠크다스상이에요.',
 '말 한마디에 부서지는 유리 멘탈 얼굴. 조심히 다뤄 주세요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 11. 바나나킥 (NORMAL)
('바나나킥',
 '짧은 중안부, 비교적 큰 입, 양쪽으로 올라간 입꼬리. 웃을 때 눈이 반달 모양으로 접히고 치아가 많이 보이는 얼굴. 밝고 장난기 넘치는 분위기.',
 '사진 속 사람의 얼굴을 노란색 바나나 모양으로 휜 옥수수 과자의 가장 넓은 부분에 합성해줘. 과자의 휘어진 형태와 오돌토돌한 질감을 유지해줘. 별다른 이유 없이 혼자 신이 난 듯한 표정으로 만들어줘.',
 '/snacks/bananakick.jpg',
 '보기만 해도 기분 좋아지는 밝은 웃음, 바나나킥상이에요.',
 '이유 없이 혼자 신난 얼굴. 무슨 일 있냐고 물어보면 더 신나요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 12. 버터링 (NORMAL)
('버터링',
 '동그란 눈, 부드럽게 휘어진 눈썹, 도톰한 입술. 눈을 지그시 뜨고 입꼬리가 자연스럽게 올라가 있는 인상. 스윗하면서도 살짝 느끼한 분위기.',
 '사진 속 사람의 얼굴을 꽃 모양 버터 쿠키 가운데에 합성해줘. 버터링 특유의 소용돌이 모양 쿠키 결이 얼굴을 감싸도록 배치해줘. 눈을 지그시 뜨고 한쪽 눈썹을 살짝 올리며 상대방에게 플러팅하는 듯한 느끼한 미소를 짓게 해줘.',
 '/snacks/butterring.jpg',
 '달콤하고 부드러운 눈빛, 스윗한 버터링상이에요.',
 '눈빛에 버터가 두 스푼. 느끼함 주의보 발령!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 13. 사브레 (NORMAL)
('사브레',
 '크고 또렷한 눈, 좁고 오뚝한 코, 정돈된 입술. 얼굴 윤곽이 부드럽고 이목구비가 섬세하며 단아하고 귀티 나는 분위기.',
 '사진 속 사람의 얼굴을 꽃 모양 버터 쿠키의 중앙에 합성해줘. 쿠키의 꽃잎 모양 테두리와 반짝이는 설탕 결정이 얼굴을 장식하듯 보이게 해줘. 턱을 살짝 들고 여유롭게 미소 짓는 고급스럽고 우아한 표정으로 만들어줘.',
 '/snacks/sabre.jpg',
 '단아하고 귀티 나는 분위기, 우아한 사브레상이에요.',
 '과자계 재벌 3세 얼굴. 부스러기도 우아하게 흘릴 것 같아요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 14. 칙촉 (NORMAL)
('칙촉',
 '짧은 얼굴과 동그란 볼, 넓고 두툼한 턱. 둥근 눈과 코, 얼굴에 군데군데 보이는 점이나 주근깨. 투박하면서도 정감 있는 분위기.',
 '사진 속 사람의 얼굴을 두툼하고 둥근 초코칩 쿠키에 합성해줘. 크고 작은 초코칩이 얼굴 주변에 콕콕 박혀 있고 양 볼에도 작은 초코칩이 점처럼 몇 개 붙어 있도록 해줘. 순하게 바라보는 어수룩한 표정으로 만들어줘.',
 '/snacks/chikchok.jpg',
 '정감 있고 포근한 인상, 볼수록 끌리는 칙촉상이에요.',
 '초코칩이 콕콕 박힌 듯한 어수룩함. 미워할 수가 없는 얼굴!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 15. 초코파이 (NORMAL)
('초코파이',
 '동그란 얼굴형과 통통한 양 볼, 처진 눈꼬리, 부드러운 턱선. 웃을 때 눈이 자연스럽게 접히며 푸근하고 인심 좋아 보이는 분위기.',
 '사진 속 사람의 얼굴을 둥근 초코 케이크 윗면의 중앙에 합성해줘. 얼굴 주변에는 초콜릿 코팅이 보이고 옆면에는 하얀 마시멜로 층이 보이도록 해줘. 눈웃음을 살짝 더하고 무엇이든 받아줄 것처럼 인자하게 미소 짓는 표정으로 만들어줘.',
 '/snacks/chocopie.jpg',
 '푸근하고 다정한 미소, 정(情) 그 자체인 초코파이상이에요.',
 '말 안 해도 다 받아줄 것 같은 얼굴. 대신 거절은 못 해요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 16. 약과 (NORMAL)
('약과',
 '짧고 둥근 얼굴, 풍부한 볼살과 처진 눈꼬리. 웃을 때 눈가와 입 주변에 자연스럽게 주름이 생기는 얼굴. 할머니처럼 구수하고 친근한 분위기.',
 '사진 속 사람의 얼굴을 꽃 모양 전통 약과의 가운데에 합성해줘. 약과에 발린 조청의 윤기가 얼굴 가장자리까지 자연스럽게 이어지도록 해줘. 웃을 때 생기는 눈가의 잔주름을 은은하게 강조해 인자하고 구수한 표정으로 만들어줘.',
 '/snacks/yakgwa.jpg',
 '구수하고 친근한 매력, 할머니 댁 약과상이에요.',
 '웃으면 조청이 흐를 것 같은 얼굴. MZ 사이에서도 인기 폭발!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 17. 칸쵸 (NORMAL)
('칸쵸',
 '짧고 둥근 얼굴형, 짧은 중안부, 동그란 눈과 작고 둥근 코. 이목구비가 중앙에 오밀조밀하게 모여 있고 턱선이 부드러운 얼굴. 어려 보이고 귀여운 분위기.',
 '사진 속 사람의 얼굴을 동그란 비스킷의 넓은 면에 자연스럽게 합성해줘. 칸쵸 특유의 그림과 무늬가 얼굴 주변에 일부 남아 있도록 해줘. 입꼬리를 살짝 올리고 눈에 생기를 더해 세상 물정 모르는 듯한 순진하고 귀여운 표정으로 만들어줘.',
 '/snacks/kancho.jpg',
 '동글동글 귀여운 인상, 사랑스러운 칸쵸상이에요.',
 '세상 물정 하나도 모르는 얼굴. 과자에 그림까지 그려져 있을 것 같아요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 18. 오징어땅콩 (NORMAL)
('오징어땅콩',
 '짧고 둥근 얼굴과 넓은 턱, 두툼한 볼살과 둥근 코끝. 눈의 크기가 비교적 작고 하관이 묵직한 얼굴. 성숙하면서도 동네 아저씨 같은 친숙한 분위기.',
 '사진 속 사람의 얼굴을 동그란 땅콩볼 과자의 정면에 합성해줘. 노릇하게 구워진 과자 껍질과 갈색 얼룩이 얼굴을 둥글게 감싸도록 해줘. 눈을 살짝 가늘게 뜨고 입을 꾹 다물어 세상살이를 다 아는 듯한 중후한 표정으로 만들어줘.',
 '/snacks/squid-peanut.jpg',
 '든든하고 친숙한 분위기, 믿음직한 오징어땅콩상이에요.',
 '세상살이 다 아는 동네 아저씨 얼굴. 맥주 한 캔이 절로 생각나요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 19. 짱구 (NORMAL)
('짱구',
 '동그랗게 튀어나온 양 볼, 짧은 중안부와 턱, 비교적 진한 눈썹과 또렷한 눈동자. 웃을 때 볼살이 특히 두드러지는 못 말리는 장난꾸러기 분위기.',
 '사진 속 사람의 얼굴을 둥글고 볼록하게 말린 갈색 과자의 넓은 면에 합성해줘. 양 볼이 과자의 볼록한 부분과 자연스럽게 맞닿도록 배치해줘. 눈동자는 옆을 바라보게 하고 입은 살짝 삐죽 내밀어 사고를 치고도 모른 척하는 표정으로 만들어줘.',
 '/snacks/jjanggu.jpg',
 '동그란 볼이 귀여운 장난꾸러기, 짱구상이에요.',
 '사고 치고 모른 척하는 표정이 이미 완성된 얼굴!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 20. 별 따먹자 (NORMAL)
('별 따먹자',
 '작은 얼굴과 살짝 뾰족한 턱 끝, 크고 반짝이는 눈, 자연스럽게 올라간 입꼬리. 표정이 풍부하고 카메라를 의식한 포즈가 자연스러운 아이돌 지망생 같은 분위기.',
 '사진 속 사람의 얼굴을 별 모양 쌀과자의 중앙에 합성해줘. 별의 다섯 꼭짓점과 하얀 설탕 코팅이 얼굴 주변에 잘 보이도록 해줘. 눈동자에 작은 별 모양의 반사광을 더하고 입술을 살짝 오므려 자신이 세상에서 가장 귀엽다고 생각하는 듯한 아이돌 셀카 표정으로 만들어줘.',
 '/snacks/byeolttamokja.jpg',
 '반짝반짝 빛나는 눈망울, 아이돌 같은 별 따먹자상이에요.',
 '본인이 세상에서 제일 귀엽다고 생각하는 얼굴. 셀카 각도 연구 끝!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 21. 자갈치 (NORMAL)
('자갈치',
 '입의 가로 폭이 넓고 위아래 입술이 도톰한 얼굴. 입술이 살짝 앞으로 돌출되어 있거나 무표정일 때도 입이 가장 먼저 눈에 들어오는 인상. 입이 먼저 인사하는 듯한 익살스러운 분위기.',
 '사진 속 사람의 얼굴을 문어 모양 과자의 둥근 머리 부분에 합성해줘. 아래쪽의 문어 다리 형태가 잘 보이도록 해줘.',
 '/snacks/jagalchi.jpg',
 '입매가 시원한 매력, 유쾌한 자갈치상이에요.',
 '입이 먼저 인사하는 얼굴. 문어 다리보다 입술이 먼저 보여요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 22. 닭다리 (NORMAL)
('닭다리',
 '넓고 강한 턱과 발달한 광대, 굵은 눈썹과 넓은 코. 얼굴 윤곽이 울퉁불퉁하고 이목구비의 선이 굵은 얼굴. 건장하고 힘이 세 보이는 분위기.',
 '사진 속 사람의 얼굴을 닭다리 모양 과자의 두툼한 살 부분에 합성해줘. 턱에 살짝 힘을 주고 눈빛을 진지하게 만들어 운동하기 직전처럼 비장한 표정으로 만들어줘.',
 '/snacks/dakdari.jpg',
 '선 굵은 이목구비, 듬직한 닭다리상이에요.',
 '3대 500 칠 것 같은 얼굴. 과자도 근육질이에요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 23. 초코송이 (NORMAL)
('초코송이',
 '짧고 둥근 얼굴형, 짧은 중안부, 크고 또렷한 눈, 작은 코와 입. 볼살이 적당히 있으며 단발머리나 앞머리가 잘 어울리는 인상. 귀엽고 풋풋한 중학생 분위기.',
 '사진 속 사람의 얼굴을 버섯 모양 과자의 크래커 줄기 부분에 합성해줘.',
 '/snacks/chocosongi.jpg',
 '풋풋하고 귀여운 분위기, 앙증맞은 초코송이상이에요.',
 '중학교 졸업앨범에서 막 튀어나온 얼굴. 버섯머리가 잘 어울려요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 24. 쫄병 (NORMAL)
('쫄병',
 '작고 오밀조밀한 이목구비, 짧은 코와 턱, 활짝 웃는 표정. 눈썹과 입꼬리의 움직임이 크고 표정에 장난기가 가득한 까불까불한 잼민이 분위기.',
 '사진 속 사람의 얼굴을 꼬불꼬불한 라면 과자 덩어리 가운데에 합성해줘. 얼굴 주변으로 라면 면발과 양념 가루가 보이도록 해줘. 앞니가 조금 보이도록 개구지게 웃는 표정으로 만들어줘.',
 '/snacks/jjolbyeong.jpg',
 '표정이 풍부하고 발랄한 쫄병상이에요.',
 '까불까불 잼민이 에너지 MAX. 가만히 있는 걸 본 적이 없어요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 25. 빼빼로 (NORMAL)
('빼빼로',
 '가로 폭이 좁고 세로로 긴 얼굴형, 볼살이 적고 광대와 턱선이 도드라지는 얼굴. 길고 가느다란 콧대와 얇은 입술. 전체적으로 깡마르고 어딘가 기력이 없어 보이는 멸치 같은 분위기.',
 '사진 속 사람의 얼굴을 빼빼로의 초콜릿 코팅 부분에 합성해줘. 빼빼로 특유의 길쭉한 형태와 아래쪽 비스킷 손잡이가 잘 보이도록 해줘. 눈에 힘을 살짝 풀고 입을 힘없이 다물어 바람만 불어도 날아갈 것 같은 허약한 분위기를 더해줘.',
 '/snacks/pepero.jpg',
 '길쭉하고 늘씬한 라인, 슬림한 빼빼로상이에요.',
 '바람 불면 날아갈 것 같은 멸치 얼굴. 밥 좀 챙겨 드세요!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 26. 양파링 (NORMAL)
('양파링',
 '둥글고 넓은 얼굴형, 통통한 볼살과 부드러운 턱선. 동그란 눈과 둥근 코끝, 전체적으로 이목구비에 각이 없는 얼굴. 순박하면서도 어딘가 맹하고 허술해 보이는 분위기.',
 '사진 속 사람의 얼굴을 양파링 가운데 뚫린 공간에 쏙 들어가도록 합성해줘. 양파링이 얼굴 외곽을 둥글게 감싸고 과자 특유의 연한 노란색과 거친 질감이 잘 보이도록 해줘. 초점이 살짝 풀린 눈과 입을 조금 벌린 표정으로 아무 생각 없이 멍하니 있는 듯한 분위기를 더해줘.',
 '/snacks/onionring.jpg',
 '둥글둥글 순박한 매력, 편안한 양파링상이에요.',
 '무슨 생각 하냐고 물으면 ''아무 생각 없는데?'' 할 얼굴!',
 'NORMAL',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 27. 가나 초콜릿 (RARE)
('가나 초콜릿',
 '양쪽 눈꼬리가 눈 앞머리보다 확연하게 아래로 처져 있는 얼굴. 눈썹 끝도 아래로 휘어져 있고 무표정일 때도 살짝 슬퍼 보이는 달달하고 부드러운 분위기.',
 '사진 속 사람의 실제 얼굴을 판 초콜릿의 네모난 조각마다 하나씩 합성해줘. 각 조각의 얼굴은 원본과 동일하게 유지하고 초콜릿만 아래쪽으로 갈수록 조금씩 녹아내리도록 표현해줘. 사람은 눈에 물기가 살짝 맺힌 채 애처롭게 미소 짓고 있게 해줘. 아래쪽 조각으로 갈수록 표정만 조금씩 슬퍼지게 해줘.',
 '/snacks/ghana.jpg',
 '부드럽고 달콤한 눈매, 녹아드는 가나 초콜릿상이에요. (레어)',
 '눈꼬리부터 녹아내리는 애처로움. 보는 사람 마음도 녹아요! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 28. 하리보 (RARE)
('하리보',
 '양 볼이 유독 동그랗고 볼록하며 턱과 볼의 경계가 부드러운 얼굴. 웃을 때 볼살이 눈 아래까지 올라오고 턱이 짧게 보이는 말랑말랑한 귀염상.',
 '사진 속 사람의 실제 얼굴을 투명한 빨간 곰 모양 젤리의 얼굴 부분에 합성해줘. 사람의 피부와 얼굴형은 그대로 유지하고 얼굴 주변에만 젤리의 투명한 광택이 자연스럽게 반사되도록 해줘. 곰 젤리의 배는 통통하게 튀어나와 있고 짧은 팔다리를 벌린 채 해맑게 웃고 있는 모습으로 만들어줘.',
 '/snacks/haribo.jpg',
 '말랑말랑 볼살이 사랑스러운 하리보상이에요. (레어)',
 '볼을 한 번 꼬집어 보고 싶게 만드는 젤리 얼굴! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 29. 왕꿈틀이 (RARE)
('왕꿈틀이',
 '얼굴의 세로 길이가 가로 폭에 비해 유독 길거나 중안부가 매우 긴 얼굴. 코가 길고 양 볼의 폭이 좁으며 턱 끝까지 길게 이어지는 인상.',
 '사진 속 사람의 실제 얼굴을 분홍색, 주황색, 초록색이 섞인 길쭉한 지렁이 젤리의 중앙 부분에 합성해줘. 사람의 얼굴을 늘려 모양대로 휘어있게 해줘. 사람은 자신의 모습에 아무런 이상함을 느끼지 못하는 듯 진지한 무표정을 짓고 있게 해줘.',
 '/snacks/wangkkumteuri.jpg',
 '길고 시원한 얼굴선, 독보적인 왕꿈틀이상이에요. (레어)',
 '세로로 길어도 너무 길어요. 본인만 모르는 꿈틀이 얼굴! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 30. 뿌셔뿌셔 (RARE)
('뿌셔뿌셔',
 '한쪽 입꼬리가 반대쪽보다 유독 크게 올라가 있고 좌우 표정의 비대칭이 뚜렷한 얼굴. 한쪽 눈썹이 올라가거나 한쪽 눈을 살짝 찡그리고 있는 얄밉고 짓궂은 분위기.',
 '사진 속 사람의 실제 얼굴을 네모난 라면 과자의 중앙에 합성해줘. 한쪽 입꼬리를 살짝 올리고 상대방을 약 올리는 듯한 미소를 짓게 해줘. 얼굴 주변의 라면 과자에 큰 금이 가면서 사방으로 조각과 부스러기가 튀는 순간을 표현해줘. 사람의 얼굴은 부서지거나 갈라지지 않고 표정을 그대로 유지하게 해줘.',
 '/snacks/ppusyeoppusyeo.jpg',
 '개성 있는 비대칭 미소, 매력적인 뿌셔뿌셔상이에요. (레어)',
 '한쪽 입꼬리만 올라간 얄미움. 부숴 버리고 싶은 얼굴! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 31. 오감자 (RARE)
('오감자',
 '얼굴 크기에 비해 눈의 가로세로 크기가 유독 크고 눈동자와 흰자가 또렷하게 보이는 얼굴. 눈썹이 올라가 있거나 눈을 크게 뜨고 있는 표정. 순박하고 정겨운 강원도 감자 분위기.',
 '사진 속 사람의 실제 얼굴을 모자를 아저씨 캐릭터의 얼굴 부분에 합성해줘. 원래의 큰 눈을 그대로 살리면서 오감자 과자를 들고 깜짝 놀란 듯한 표정으로 만들어줘.',
 '/snacks/ogamja.jpg',
 '크고 맑은 눈망울, 순박한 오감자상이에요. (레어)',
 '늘 깜짝 놀란 듯한 왕눈이. 강원도 감자밭이 고향인 얼굴! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 32. 고래밥 (RARE)
('고래밥',
 '얼굴 크기에 비해 입의 가로 폭이 유독 좁고 입술이 작고 오밀조밀한 얼굴. 입 주변의 여백이 넓고 입술을 살짝 오므리고 있는 앙증맞은 분위기.',
 '사진 속 사람의 실제 얼굴을 고래 과자의 얼굴 부분에 합성해줘.',
 '/snacks/goraebap.jpg',
 '앙증맞은 입매가 귀여운 고래밥상이에요. (레어)',
 '입이 너무 작아서 과자도 한 알씩만 먹을 것 같아요! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 33. 죠리퐁 (RARE)
('죠리퐁',
 '눈, 코, 입이 얼굴 중앙에 유독 밀집해 있고 이목구비 하나하나의 크기가 작은 얼굴. 양 볼과 이마의 여백이 넓고 주근깨가 잘 어울리는 아기자기하고 소심한 분위기.',
 '사진 속 사람의 실제 얼굴을 작은 곡물 과자 수십 알에 각각 합성하고 과자들이 우유 그릇에 둥둥 떠 있게 해줘. 모든 과자에 동일 인물의 얼굴을 유지해줘.',
 '/snacks/jolipong.jpg',
 '아기자기한 이목구비, 사랑스러운 죠리퐁상이에요. (레어)',
 '이목구비가 가운데로 모이다 못해 우유에 둥둥 떠다녀요! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 34. 꼬북칩 (RARE)
('꼬북칩',
 '한쪽 눈을 확실하게 감고 반대쪽 눈은 뜬 윙크 표정. 좌우 눈의 개방 정도 차이가 크고 한쪽 볼과 입꼬리가 함께 올라가 있는 장난꾸러기 분위기.',
 '사진 속 사람의 실제 얼굴을 네 겹으로 겹친 꼬북칩의 각 층에 하나씩 합성해줘. 과자의 층이 부채처럼 살짝 벌어져 같은 사람의 얼굴 네 개가 겹쳐 보이게 해줘. 각 얼굴의 형태와 비율은 동일하게 유지해줘.',
 '/snacks/kkobukchip.jpg',
 '윙크 한 번에 반하게 만드는 꼬북칩상이에요. (레어)',
 '윙크가 네 겹으로 겹쳐 보이는 장난꾸러기. 겹겹이 얄미워요! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 35. 뻥튀기 (RARE)
('뻥튀기',
 '양 볼에 공기를 넣어 부풀리고 입술을 굳게 다물거나 앞으로 오므린 표정. 볼이 팽팽하게 부풀어 있고 턱선이 볼살에 가려져 둥글게 보이는 얼굴.',
 '사진 속 사람의 볼을 부풀린 실제 표정을 그대로 유지한 채 커다란 원형 뻥튀기의 중앙에 합성해줘. 뻥튀기 자체가 공기를 가득 머금고 부풀어 오른 듯하게 연출해줘. 사람은 숨을 참고 있는 듯 눈에 살짝 힘을 주고 있게 해줘. 과자 주변에는 ‘뻥!’이라는 글자와 함께 사방으로 퍼지는 효과선을 넣어줘.',
 '/snacks/ppeongtwigi.jpg',
 '볼 빵빵 귀여운 표정, 터질 듯한 뻥튀기상이에요. (레어)',
 '볼에 바람 넣고 숨 참는 중. 곧 ''뻥!'' 하고 터질 얼굴! (레어)',
 'RARE',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP),

-- 36. 꽝(질소) (BLANK)
('꽝(질소)',
 '얼굴형, 이목구비의 크기와 배치, 표정 등에서 특정 과자와 연결할 만한 특징이 뚜렷하지 않은 얼굴. 여러 과자의 특징이 조금씩 섞여 있으나 어느 한 과자와도 높은 유사도를 보이지 않는 경우.',
 '과자 한 조각 없이 공기만 가득 차서 터질 듯이 빵빵한 과자 봉지를 만들어줘. 봉지 윗부분이 뜯어져 있고 내부의 은색 포장재와 텅 빈 공간이 잘 보이도록 해줘. 사진 속 사람의 실제 얼굴을 봉지 안쪽에 합성하고 공중에 둥둥 떠 있는 것처럼 표현해줘. 얼굴의 형태와 비율은 그대로 유지하되 눈동자는 초점을 잃고 입은 살짝 벌어진 허탈하고 어이없는 표정으로 만들어줘. 허무함이 강조되도록 해줘.',
 '/snacks/blank.jpg',
 '어느 과자에도 갇히지 않는 자유로운 얼굴, 오늘은 봉지 속 질소예요.',
 '과자는 없고 공기만 빵빵! 꽝이지만 그래서 더 웃긴 얼굴!',
 'BLANK',
 CURRENT_TIMESTAMP,
 CURRENT_TIMESTAMP);
