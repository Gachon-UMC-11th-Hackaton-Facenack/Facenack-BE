-- =========================================================
-- V7: 해커톤 시연·테스트용 회원 2명
--  - 아이디 test1 / test2, 비밀번호 둘 다 test1234 (BCrypt 해시로 저장)
--  - 로컬(H2)은 Flyway를 쓰지 않으므로 db/local/member-data.sql 에 같은 계정이 있다.
--  - 이미 같은 아이디·닉네임이 있으면 건너뛴다 (INSERT IGNORE).
--  - 서비스를 실제로 운영하게 되면 이 계정은 지우거나 비밀번호를 바꿔야 한다.
-- =========================================================
INSERT IGNORE INTO member (login_id, password, nickname, created_at, updated_at)
VALUES ('test1', '$2a$10$QYz2iy9yHp3NIG4kTHUxfuanX7.ILFsP1K900R1ry35.3WHU7KHp.', '테스터1', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
       ('test2', '$2a$10$QYz2iy9yHp3NIG4kTHUxfuanX7.ILFsP1K900R1ry35.3WHU7KHp.', '테스터2', CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6));
