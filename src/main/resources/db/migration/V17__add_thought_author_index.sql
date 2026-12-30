-- 내가 남긴 생각 목록 조회 (RQ-36, id 역순 = 최신순)
-- 계정 삭제 시 작성자의 생각 삭제(author_id 조건)도 이 인덱스를 사용한다.
CREATE INDEX idx_thought_author_id ON thought (author_id, id);
