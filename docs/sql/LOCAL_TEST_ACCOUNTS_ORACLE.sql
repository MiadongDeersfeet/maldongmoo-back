-- Local 2-account chat testing seed (Oracle).
-- Run once on local DB before using POST /api/dev/test-login/{a|b}.
--
-- Accounts:
--   local-test-a  → 테스트 A (방장)
--   local-test-b  → 테스트 B (멤버)
-- Shared room: "로컬 2계정 테스트방"

INSERT INTO TB_MEMBER (KAKAO_ID, MEMBER_NAME, PROFILE_IMAGE_URL)
SELECT 'local-test-a', '테스트 A', NULL FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM TB_MEMBER WHERE KAKAO_ID = 'local-test-a');

INSERT INTO TB_MEMBER (KAKAO_ID, MEMBER_NAME, PROFILE_IMAGE_URL)
SELECT 'local-test-b', '테스트 B', NULL FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM TB_MEMBER WHERE KAKAO_ID = 'local-test-b');

INSERT INTO TB_ROOM (ROOM_NAME, LEADER_ID, MEMBER_LIMIT)
SELECT '로컬 2계정 테스트방', m.MEMBER_ID, 10
  FROM TB_MEMBER m
 WHERE m.KAKAO_ID = 'local-test-a'
   AND NOT EXISTS (
       SELECT 1
         FROM TB_ROOM r
         JOIN TB_MEMBER lm ON lm.MEMBER_ID = r.LEADER_ID
        WHERE lm.KAKAO_ID = 'local-test-a'
          AND r.ROOM_NAME = '로컬 2계정 테스트방'
          AND r.STATUS = 'Y'
          AND r.DELETED_AT IS NULL
   );

INSERT INTO TB_ROOM_MEMBER (ROOM_ID, MEMBER_ID, ROOM_ROLE)
SELECT r.ROOM_ID, m.MEMBER_ID, 'LEADER'
  FROM TB_ROOM r
  JOIN TB_MEMBER lm ON lm.MEMBER_ID = r.LEADER_ID AND lm.KAKAO_ID = 'local-test-a'
  JOIN TB_MEMBER m ON m.KAKAO_ID = 'local-test-a'
 WHERE r.ROOM_NAME = '로컬 2계정 테스트방'
   AND r.STATUS = 'Y'
   AND r.DELETED_AT IS NULL
   AND NOT EXISTS (
       SELECT 1
         FROM TB_ROOM_MEMBER rm
        WHERE rm.ROOM_ID = r.ROOM_ID
          AND rm.MEMBER_ID = m.MEMBER_ID
          AND rm.STATUS = 'Y'
   );

INSERT INTO TB_ROOM_MEMBER (ROOM_ID, MEMBER_ID, ROOM_ROLE)
SELECT r.ROOM_ID, m.MEMBER_ID, 'MEMBER'
  FROM TB_ROOM r
  JOIN TB_MEMBER lm ON lm.MEMBER_ID = r.LEADER_ID AND lm.KAKAO_ID = 'local-test-a'
  JOIN TB_MEMBER m ON m.KAKAO_ID = 'local-test-b'
 WHERE r.ROOM_NAME = '로컬 2계정 테스트방'
   AND r.STATUS = 'Y'
   AND r.DELETED_AT IS NULL
   AND NOT EXISTS (
       SELECT 1
         FROM TB_ROOM_MEMBER rm
        WHERE rm.ROOM_ID = r.ROOM_ID
          AND rm.MEMBER_ID = m.MEMBER_ID
          AND rm.STATUS = 'Y'
   );

COMMIT;
