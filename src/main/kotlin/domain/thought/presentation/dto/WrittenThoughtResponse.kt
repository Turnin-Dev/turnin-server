package com.turnin.domain.thought.presentation.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.turnin.domain.thought.application.dto.WrittenThoughtDto
import com.turnin.domain.thought.application.dto.WrittenThoughtTargetDto
import kotlinx.serialization.Serializable

/**
 * 내가 남긴 생각 응답 바디 (내가 남긴 생각 목록 조회용)
 *
 * @property thoughtId 생각 ID
 * @property keywordName 생각을 남긴 게시물의 키워드 명 (게시물을 볼 수 없어도 제공)
 * @property content 생각 내용 (숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부
 * @property createdAt 생성 일자
 * @property target 생각을 남긴 게시물 (게시물을 볼 수 없으면 `null`)
 */
@Serializable
data class WrittenThoughtResponse(
    val thoughtId: Long,
    val keywordName: String,
    val content: String?,
    // Swagger 예시는 Jackson으로 변환되어 is 접두사가 빠지므로 이름을 명시한다. (실제 응답은 kotlinx.serialization 사용)
    @get:JsonProperty("isHidden")
    val isHidden: Boolean,
    val createdAt: Long,
    val target: WrittenThoughtTargetResponse?,
) {
    companion object {
        val sample = WrittenThoughtResponse(
            thoughtId = 5,
            keywordName = "용기",
            content = "나에게는 다시 일어서게 하는 힘이에요.",
            isHidden = false,
            createdAt = 1697961600L,
            target = WrittenThoughtTargetResponse.sample,
        )
    }
}

/**
 * 생각을 남긴 게시물(사용자 키워드) 정보 응답 바디
 *
 * @property userKeywordId 사용자 키워드(게시물) ID
 * @property owner 게시물 작성자 정보
 */
@Serializable
data class WrittenThoughtTargetResponse(
    val userKeywordId: Long,
    val owner: ThoughtAuthorResponse,
) {
    companion object {
        val sample = WrittenThoughtTargetResponse(
            userKeywordId = 3,
            owner = ThoughtAuthorResponse.sample,
        )
    }
}

fun WrittenThoughtDto.toResponse() = WrittenThoughtResponse(
    thoughtId = thoughtId,
    keywordName = keywordName,
    content = content,
    isHidden = isHidden,
    createdAt = createdAt,
    target = target?.toResponse(),
)

fun WrittenThoughtTargetDto.toResponse() = WrittenThoughtTargetResponse(
    userKeywordId = userKeywordId,
    owner = owner.toResponse(),
)
