-- 게시물이 삭제되어도 생각을 보존한다. (RQ-33 [게시물 삭제 시 생각 보존])
-- 생각은 키워드에 대해 생각 작성자가 남긴 본인의 글이므로, 게시물이 파기되면 게시물 연결만 끊는다.

-- 게시물이 없어도 키워드를 표시할 수 있도록 키워드 ID를 저장한다. (기존 생각은 게시물의 키워드로 채운다)
ALTER TABLE thought
    ADD COLUMN keyword_id BIGINT;

UPDATE thought t
SET keyword_id = uk.keyword_id
FROM user_keyword uk
WHERE uk.id = t.user_keyword_id;

-- 키워드를 기준으로 조회하지 않으므로 인덱스는 두지 않는다. (키워드는 삭제되지 않는 공유 데이터)
ALTER TABLE thought
    ALTER COLUMN keyword_id SET NOT NULL,
    ADD CONSTRAINT fk_thought_keyword FOREIGN KEY (keyword_id) REFERENCES keyword(id) ON DELETE CASCADE;

-- 게시물이 파기되면 생각은 남기고 게시물 연결만 끊는다.
ALTER TABLE thought
    ALTER COLUMN user_keyword_id DROP NOT NULL,
    DROP CONSTRAINT fk_thought_user_keyword,
    ADD CONSTRAINT fk_thought_user_keyword FOREIGN KEY (user_keyword_id) REFERENCES user_keyword(id) ON DELETE SET NULL;
