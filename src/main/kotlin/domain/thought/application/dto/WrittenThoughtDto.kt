package com.turnin.domain.thought.application.dto

import com.turnin.domain.thought.domain.model.WrittenThought

/**
 * 내가 남긴 생각 DTO (내가 남긴 생각 목록 조회용)
 *
 * @property thoughtId 생각 ID
 * @property keywordName 생각을 남긴 게시물의 키워드 명
 * @property content 생각 내용 (숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부
 * @property createdAt 생성 일자
 * @property target 생각을 남긴 게시물 (게시물을 볼 수 없으면 `null`)
 */
data class WrittenThoughtDto(
    val thoughtId: Long,
    val keywordName: String,
    val content: String?,
    val isHidden: Boolean,
    val createdAt: Long,
    val target: WrittenThoughtTargetDto?,
)

/**
 * 생각을 남긴 게시물(사용자 키워드) 정보 DTO
 *
 * @property userKeywordId 사용자 키워드(게시물) ID
 * @property owner 게시물 작성자 정보
 */
data class WrittenThoughtTargetDto(
    val userKeywordId: Long,
    val owner: ThoughtAuthorDto,
)

fun WrittenThought.toDto(): WrittenThoughtDto = WrittenThoughtDto(
    thoughtId = id.value,
    keywordName = keywordName.value,
    content = content?.value,
    isHidden = isHidden,
    createdAt = createdAt,
    target = target?.let {
        WrittenThoughtTargetDto(
            userKeywordId = it.userKeywordId.value,
            owner = ThoughtAuthorDto(
                userId = it.owner.userId.value,
                userName = it.owner.userName.value,
                profileImageUrl = it.owner.profileImageUrl,
            ),
        )
    },
)
