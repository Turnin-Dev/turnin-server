package com.turnin.domain.thought.domain.model

import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId

/**
 * 생각 모델
 *
 * 게시물(사용자 키워드)의 키워드에 대해 다른 사용자가 남기는 단방향 글이다. (답글 없음, 수정 불가)
 *
 * @property id 생각 ID
 * @property userKeywordId 생각이 달린 사용자 키워드(게시물) ID
 * @property authorId 생각 작성자 ID
 * @property content 생각 내용
 * @property createdAt 생성 일자
 */
data class Thought(
    val id: ThoughtId,
    val userKeywordId: UserKeywordId,
    val authorId: UserId,
    val content: ThoughtContent,
    val createdAt: Long,
)
