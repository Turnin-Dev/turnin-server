package com.turnin.domain.userKeyword.presentation.dto

import com.turnin.domain.userKeyword.application.dto.UserKeywordPatchDto
import kotlinx.serialization.Serializable

/**
 * 사용자 키워드 수정 요청 바디 (키워드 자체는 수정할 수 없으므로 내용만 받는다)
 *
 * @property userKeywordId 사용자 키워드 ID
 * @property description 키워드 내용
 */
@Serializable
data class UpdateUserKeywordRequest(
    val userKeywordId: Long,
    val description: String,
) {
    companion object {
        val sample = UpdateUserKeywordRequest(
            userKeywordId = 1L,
            description = "새로운 키워드 설명",
        )
    }
}

fun UpdateUserKeywordRequest.toDto() = UserKeywordPatchDto(
    userKeywordId = userKeywordId,
    description = description,
)
