-- 로컬(H2) 시연·테스트용 회원. 운영은 db/migration/V7__insert_test_members.sql 에 같은 계정이 있다.
-- 아이디 test1 / test2, 비밀번호 둘 다 test1234
INSERT INTO member (login_id, password, nickname, created_at, updated_at)
VALUES ('test1', '$2a$10$QYz2iy9yHp3NIG4kTHUxfuanX7.ILFsP1K900R1ry35.3WHU7KHp.', '테스터1', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('test2', '$2a$10$QYz2iy9yHp3NIG4kTHUxfuanX7.ILFsP1K900R1ry35.3WHU7KHp.', '테스터2', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
