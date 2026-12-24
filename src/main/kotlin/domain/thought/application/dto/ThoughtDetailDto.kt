package com.turnin.domain.thought.application.dto

import com.turnin.domain.thought.domain.model.ThoughtDetail

/**
 * 생각 상세 DTO (목록 조회용)
 *
 * @property thoughtId 생각 ID
 * @property content 생각 내용
 * @property createdAt 생성 일자
 * @property author 작성자 정보
 */
data class ThoughtDetailDto(
    val thoughtId: Long,
    val content: String,
    val createdAt: Long,
    val author: ThoughtAuthorDto,
)

/**
 * 생각 작성자 정보 DTO
 *
 * @property userId 작성자 ID
 * @property userName 작성자 이름
 * @property profileImageUrl 작성자 프로필 사진 url
 */
data class ThoughtAuthorDto(
    val userId: Long,
    val userName: String,
    val profileImageUrl: String?,
)

fun ThoughtDetail.toDto(): ThoughtDetailDto = ThoughtDetailDto(
    thoughtId = thought.id.value,
    content = thought.content.value,
    createdAt = thought.createdAt,
    author = ThoughtAuthorDto(
        userId = author.userId.value,
        userName = author.userName.value,
        profileImageUrl = author.profileImageUrl,
    ),
)
