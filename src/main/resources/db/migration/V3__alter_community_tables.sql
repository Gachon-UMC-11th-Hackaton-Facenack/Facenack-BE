-- =====================================================================
-- V3: 커뮤니티 도메인 스키마 변경 (post, comment, post_like)
--
-- 담당  : 커뮤니티
-- 범위  : member, snack 테이블은 건드리지 않습니다.
-- 기준  : 기능명세 7~12, API 명세 4~6, 와이어프레임 06~10
--
-- [확정된 내용]
--   · 게시물 삭제는 hard delete (V1의 ON DELETE CASCADE 활용)
--     → status 값에 DELETED 를 두지 않음. PUBLIC / BLINDED 만 사용
--   · status 는 신고 누적 자동 숨김 전용 (기능명세 11-5)
--   · 생성 결과 1개당 게시글 1개 (GEN409) → generation_id UNIQUE
--   · content 는 사용자 입력이 아니라 generation 의 "뽑힌 이유"를 서버가 복사
--   · 좋아요 정렬은 누적(전체) 기준. 주간 랭킹은 추가 과제로 분리 (2026-12-16 확정)
--
-- [미정 — 확정되면 V4 이상으로 추가]
--   · generation 테이블 생성 시점 → 확정 후 FK 추가 (아래 TODO)
--   · 뽑힌 이유를 1개만 저장하는지 3개 전부인지 → content 길이 재검토
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. post
-- ---------------------------------------------------------------------

-- 1-1) 합성 이미지 컬럼명을 API 응답 필드명(resultImageUrl)과 일치시킴
--      CHANGE COLUMN 은 기존 데이터를 그대로 유지합니다.
ALTER TABLE post
    CHANGE COLUMN image_url result_image_url VARCHAR(500) NOT NULL COMMENT 'AI 합성 이미지 URL';

-- 1-2) 생성 결과 연결
--      TODO: generation 테이블 생성 후 아래 FK 를 별도 마이그레이션으로 추가
--            ALTER TABLE post ADD CONSTRAINT fk_post_generation
--                FOREIGN KEY (generation_id) REFERENCES generation (generation_id);
ALTER TABLE post
    ADD COLUMN generation_id BIGINT NOT NULL COMMENT '생성 결과 ID (결과 1개당 게시글 1개)' AFTER snack_id;

-- 기존 행이 있으면 MySQL 이 generation_id 를 전부 0 으로 채우기 때문에,
-- 바로 UNIQUE 를 걸면 Duplicate entry '0' 으로 실패합니다.
-- DDL 은 롤백되지 않으므로 위 컬럼만 남은 채 마이그레이션이 멈춥니다.
-- post_id 는 PK 라 값이 겹치지 않으므로 임시값으로 채워 충돌을 없앱니다.
-- (운영 전 단계라 실제 영향 행은 0건입니다.)
UPDATE post SET generation_id = post_id WHERE generation_id = 0;

ALTER TABLE post
    ADD CONSTRAINT uk_post_generation UNIQUE (generation_id);

-- 1-3) 댓글 수 (목록 카드에 표시, 댓글 작성/삭제 시 UPDATE 로 원자적 증감)
ALTER TABLE post
    ADD COLUMN comment_count INT NOT NULL DEFAULT 0 COMMENT '댓글 수' AFTER like_count;

-- DEFAULT 0 은 기존 행에도 0 을 넣기 때문에, 이미 달려 있던 댓글이 집계에서 빠집니다.
-- 이후 증감은 +1/-1 로만 이뤄져 어긋난 값이 영구히 유지되므로 여기서 한 번 맞춥니다.
UPDATE post p
SET comment_count = (SELECT COUNT(*) FROM comment c WHERE c.post_id = p.post_id);

-- 1-4) 노출 상태 (신고 10회 이상 누적 시 BLINDED)
ALTER TABLE post
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' COMMENT 'PUBLIC / BLINDED' AFTER content;

-- 1-5) 인덱스 교체
--      목록 조회에 status 조건이 항상 붙기 때문에,
--      status 가 선행 컬럼이 아니면 기존 인덱스를 탈 수 없습니다.
ALTER TABLE post
    DROP INDEX idx_post_like_count;

-- 좋아요순: WHERE status = 'PUBLIC' ORDER BY like_count DESC, post_id DESC
CREATE INDEX idx_post_status_like_count ON post (status, like_count, post_id);

-- 최신순:   WHERE status = 'PUBLIC' ORDER BY post_id DESC
CREATE INDEX idx_post_status_id ON post (status, post_id);

-- 내 게시물: WHERE member_id = ? AND status = 'PUBLIC' ORDER BY post_id DESC
CREATE INDEX idx_post_member_status ON post (member_id, status, post_id);


-- ---------------------------------------------------------------------
-- 2. comment
-- ---------------------------------------------------------------------

-- 2-1) 노출 상태 (댓글도 신고 대상 — 기능명세 11-2)
ALTER TABLE comment
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' COMMENT 'PUBLIC / BLINDED' AFTER content;

-- 2-2) 댓글 목록 조회용
--      WHERE post_id = ? AND status = 'PUBLIC' ORDER BY comment_id ASC
--      (기능명세 10-3 "목록 맨 아래에 붙임" → 오래된 순)
CREATE INDEX idx_comment_post_status ON comment (post_id, status, comment_id);


-- ---------------------------------------------------------------------
-- 3. post_like
-- ---------------------------------------------------------------------
-- 변경 없음.
--   · UNIQUE (post_id, member_id) 는 V1 에 이미 있음 → 좋아요 중복 방지
--   · ON DELETE CASCADE 도 V1 에 이미 있음 → 게시물 삭제 시 함께 삭제
--
-- 좋아요 정렬은 누적 기준으로 확정됐다 (2026-12-16). post.like_count 컬럼만으로 처리되므로
-- 지금은 추가 인덱스가 필요 없다. 주간 랭킹은 추가 과제로 분리됐고, 집계에 쓸
-- post_like.created_at 은 V1 에 이미 있다. 추가 과제 진행 시 아래 인덱스를 별도 마이그레이션으로 추가:
--   CREATE INDEX idx_post_like_created_at ON post_like (created_at, post_id);
