-- 사용자
CREATE TABLE member (
                        member_id  BIGINT       NOT NULL AUTO_INCREMENT,
                        nickname   VARCHAR(30)  NOT NULL,
                        login_id   VARCHAR(50)  NOT NULL,
                        password   VARCHAR(100) NOT NULL COMMENT '해시된 비밀번호',
                        created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                        updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                        PRIMARY KEY (member_id),
                        CONSTRAINT uk_member_login_id UNIQUE (login_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 과자
CREATE TABLE snack (
                       snack_id    BIGINT       NOT NULL AUTO_INCREMENT,
                       name        VARCHAR(50)  NOT NULL,
                       base_url    VARCHAR(500) NOT NULL COMMENT '과자 기본 이미지 URL',
                       description VARCHAR(500) NOT NULL,
                       created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                       updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                       PRIMARY KEY (snack_id),
                       CONSTRAINT uk_snack_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 게시글
CREATE TABLE post (
                      post_id    BIGINT        NOT NULL AUTO_INCREMENT,
                      member_id  BIGINT        NOT NULL,
                      snack_id   BIGINT        NOT NULL,
                      image_url  VARCHAR(500)  NOT NULL COMMENT 'AI 합성 이미지 URL (ERD에 없어 추가)',
                      like_count INT           NOT NULL DEFAULT 0 COMMENT 'ERD의 like (예약어라 변경)',
                      content    VARCHAR(1000) NOT NULL,
                      created_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                      updated_at DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                      PRIMARY KEY (post_id),
                      CONSTRAINT fk_post_member FOREIGN KEY (member_id) REFERENCES member (member_id),
                      CONSTRAINT fk_post_snack FOREIGN KEY (snack_id) REFERENCES snack (snack_id),
                      INDEX idx_post_like_count (like_count, post_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 댓글
CREATE TABLE comment (
                         comment_id BIGINT       NOT NULL AUTO_INCREMENT,
                         post_id    BIGINT       NOT NULL,
                         member_id  BIGINT       NOT NULL,
                         content    VARCHAR(500) NOT NULL,
                         created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                         updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                         PRIMARY KEY (comment_id),
                         CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES post (post_id) ON DELETE CASCADE,
                         CONSTRAINT fk_comment_member FOREIGN KEY (member_id) REFERENCES member (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 좋아요 (ERD의 like, 예약어라 post_like로 변경)
CREATE TABLE post_like (
                           like_id    BIGINT      NOT NULL AUTO_INCREMENT,
                           post_id    BIGINT      NOT NULL,
                           member_id  BIGINT      NOT NULL,
                           created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                           updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
                           PRIMARY KEY (like_id),
                           CONSTRAINT uk_post_like_post_member UNIQUE (post_id, member_id),
                           CONSTRAINT fk_post_like_post FOREIGN KEY (post_id) REFERENCES post (post_id) ON DELETE CASCADE,
                           CONSTRAINT fk_post_like_member FOREIGN KEY (member_id) REFERENCES member (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;