package com.turnin.domain.thought.presentation.dto

import kotlinx.serialization.Serializable

/**
 * 생각 작성 요청 바디
 *
 * @property content 생각 내용
 */
@Serializable
data class CreateThoughtRequest(
    val content: String,
) {
    companion object {
        val sample = CreateThoughtRequest(
            content = "힘들 때마다 다시 시작하게 해주는 말이에요.",
        )
    }
}
