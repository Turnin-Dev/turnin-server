package com.turnin.domain.thought.application.dto

import com.turnin.domain.thought.domain.model.Thought

/**
 * 생각 DTO
 *
 * @property id 생각 ID
 * @property userKeywordId 생각이 달린 사용자 키워드(게시물) ID
 * @property authorId 생각 작성자 ID
 * @property content 생각 내용
 * @property createdAt 생성 일자
 */
data class ThoughtDto(
    val id: Long,
    val userKeywordId: Long,
    val authorId: Long,
    val content: String,
    val createdAt: Long,
)

fun Thought.toDto(): ThoughtDto = ThoughtDto(
    id = id.value,
    userKeywordId = userKeywordId.value,
    authorId = authorId.value,
    content = content.value,
    createdAt = createdAt,
)
