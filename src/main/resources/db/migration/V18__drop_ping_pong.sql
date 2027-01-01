-- 핑퐁 제거 (다양한 생각으로 대체, RQ-33)
-- 코드는 archive/ping-pong 브랜치에 보관한다. 다시 쓰게 되면 새 마이그레이션으로 테이블을 만든다.

-- 핑퐁 알림 (알림 유형을 코드에서 제거하므로, 남아 있으면 알림 목록 조회가 실패한다)
DELETE FROM notification WHERE noti_type IN ('PING_PONG_QUESTION', 'PING_PONG_ANSWER');

-- 답변이 질문을 참조하므로 답변부터 삭제한다. 인덱스와 제약 조건은 테이블과 함께 삭제된다.
DROP TABLE IF EXISTS ping_pong_answer;
DROP TABLE IF EXISTS ping_pong;

-- content_report의 핑퐁 신고 기록과 content_report_type의 PING_PONG_* 값은 지난 신고 기록 때문에 남긴다.
