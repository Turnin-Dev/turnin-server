package com.turnin.domain.thought.presentation.dto

import com.turnin.domain.thought.application.dto.ThoughtAuthorDto
import com.turnin.domain.thought.application.dto.ThoughtDetailDto
import kotlinx.serialization.Serializable

/**
 * 생각 상세 응답 바디 (목록 조회용)
 *
 * @property thoughtId 생각 ID
 * @property content 생각 내용
 * @property createdAt 생성 일자
 * @property author 작성자 정보
 */
@Serializable
data class ThoughtDetailResponse(
    val thoughtId: Long,
    val content: String,
    val createdAt: Long,
    val author: ThoughtAuthorResponse,
) {
    companion object {
        val sample = ThoughtDetailResponse(
            thoughtId = 2,
            content = "힘들 때마다 다시 시작하게 해주는 말이에요.",
            createdAt = 1697875200L,
            author = ThoughtAuthorResponse.sample,
        )
    }
}

/**
 * 생각 작성자 정보 응답 바디
 *
 * @property userId 작성자 ID
 * @property userName 작성자 이름
 * @property profileImageUrl 작성자 프로필 사진 url
 */
@Serializable
data class ThoughtAuthorResponse(
    val userId: Long,
    val userName: String,
    val profileImageUrl: String?,
) {
    companion object {
        val sample = ThoughtAuthorResponse(
            userId = 2,
            userName = "홍길동",
            profileImageUrl = "https://example.com/profile.jpg",
        )
    }
}

fun ThoughtDetailDto.toResponse() = ThoughtDetailResponse(
    thoughtId = thoughtId,
    content = content,
    createdAt = createdAt,
    author = author.toResponse(),
)

fun ThoughtAuthorDto.toResponse() = ThoughtAuthorResponse(
    userId = userId,
    userName = userName,
    profileImageUrl = profileImageUrl,
)
