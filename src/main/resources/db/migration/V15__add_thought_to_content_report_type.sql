-- 콘텐츠 신고 대상 유형에 다양한 생각 추가 (content_id: thought.id)
-- PostgreSQL 12 이상은 트랜잭션 안에서 enum 값을 추가할 수 있다. (같은 트랜잭션에서 새 값을 사용하지 않는 경우)
ALTER TYPE content_report_type ADD VALUE IF NOT EXISTS 'THOUGHT';
