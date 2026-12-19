package com.turnin.domain.thought.presentation.dto

import com.turnin.domain.thought.application.dto.ThoughtDto
import kotlinx.serialization.Serializable

/**
 * 생각 응답 바디
 *
 * @property id 생각 ID
 * @property userKeywordId 생각이 달린 사용자 키워드(게시물) ID
 * @property authorId 생각 작성자 ID
 * @property content 생각 내용
 * @property createdAt 생성 일자
 */
@Serializable
data class ThoughtResponse(
    val id: Long,
    val userKeywordId: Long,
    val authorId: Long,
    val content: String,
    val createdAt: Long,
) {
    companion object {
        val sample = ThoughtResponse(
            id = 1,
            userKeywordId = 1,
            authorId = 2,
            content = "힘들 때마다 다시 시작하게 해주는 말이에요.",
            createdAt = 1697875200L,
        )
    }
}

fun ThoughtDto.toResponse() = ThoughtResponse(
    id = id,
    userKeywordId = userKeywordId,
    authorId = authorId,
    content = content,
    createdAt = createdAt,
)
