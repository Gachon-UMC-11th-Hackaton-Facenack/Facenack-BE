-- =====================================================================
-- V8: 과자 봉투 사진 경로 추가 (snack.package_image_url)
--
-- 담당  : 이미지 생성
-- 용도  : POST /api/generations 응답 rankings[].packageImageUrl
--
-- [규칙]
--   · 봉투 사진은 과자 사진과 같은 영문 이름 + .png 로 snacks/packages/ 아래에 둔다
--       예) /snacks/ace.jpg  →  /snacks/packages/ace.png
--   · 꽝(BLANK)은 봉투 사진이 없어 기존 과자 사진(/snacks/blank.jpg)을 그대로 쓴다
--   · 원본 파일 이름 '신짱.png' 은 DB 과자 '짱구'(jjanggu) 의 봉투다
-- =====================================================================

ALTER TABLE snack ADD COLUMN package_image_url VARCHAR(255) NULL;

UPDATE snack
SET package_image_url = REPLACE(REPLACE(snack_image_url, '/snacks/', '/snacks/packages/'), '.jpg', '.png')
WHERE grade <> 'BLANK';

UPDATE snack
SET package_image_url = snack_image_url
WHERE grade = 'BLANK';

ALTER TABLE snack MODIFY COLUMN package_image_url VARCHAR(255) NOT NULL;
