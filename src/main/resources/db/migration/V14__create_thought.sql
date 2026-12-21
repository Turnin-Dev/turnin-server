-- 다양한 생각: 게시물(user_keyword)의 키워드에 대해 다른 사용자가 남기는 단방향 글
CREATE TABLE thought (
    id              BIGSERIAL PRIMARY KEY,
    user_keyword_id BIGINT       NOT NULL,
    author_id       BIGINT       NOT NULL,
    content         VARCHAR(150) NOT NULL,
    hidden_at       TIMESTAMPTZ, -- 신고 누적으로 숨김 처리된 시각
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_thought_user_keyword FOREIGN KEY (user_keyword_id) REFERENCES user_keyword(id) ON DELETE CASCADE,
    CONSTRAINT fk_thought_author FOREIGN KEY (author_id) REFERENCES "user"(id) ON DELETE CASCADE,
    -- 동일 사용자는 동일 게시물에 생각을 1개만 작성할 수 있다.
    CONSTRAINT uq_thought_user_keyword_author UNIQUE (user_keyword_id, author_id)
);

-- 게시물별 생각 목록 조회 (id 역순 = 최신순)
CREATE INDEX idx_thought_user_keyword_id ON thought (user_keyword_id, id);

-- 게시물의 생각 받기 여부
ALTER TABLE user_keyword
    ADD COLUMN thought_enabled BOOLEAN NOT NULL DEFAULT TRUE;
