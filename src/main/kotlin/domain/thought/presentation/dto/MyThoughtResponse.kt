package com.turnin.domain.thought.presentation.dto

import com.fasterxml.jackson.annotation.JsonProperty
import com.turnin.domain.thought.application.dto.MyThoughtDto
import kotlinx.serialization.Serializable

/**
 * 내가 남긴 생각 응답 바디
 *
 * @property thoughtId 생각 ID
 * @property content 생각 내용 (숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부 (`true`이면 다시 남길 수 없다)
 * @property createdAt 생성 일자
 */
@Serializable
data class MyThoughtResponse(
    val thoughtId: Long,
    val content: String?,
    // Swagger 예시는 Jackson으로 변환되어 is 접두사가 빠지므로 이름을 명시한다. (실제 응답은 kotlinx.serialization 사용)
    @get:JsonProperty("isHidden")
    val isHidden: Boolean,
    val createdAt: Long,
) {
    companion object {
        val sample = MyThoughtResponse(
            thoughtId = 5,
            content = "나에게는 다시 일어서게 하는 힘이에요.",
            isHidden = false,
            createdAt = 1697961600L,
        )
    }
}

fun MyThoughtDto.toResponse() = MyThoughtResponse(
    thoughtId = thoughtId,
    content = content,
    isHidden = isHidden,
    createdAt = createdAt,
)
