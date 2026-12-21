package com.turnin.domain.thought.application.dto

import com.turnin.domain.thought.domain.model.MyThought

/**
 * 내가 남긴 생각 DTO
 *
 * @property thoughtId 생각 ID
 * @property content 생각 내용 (숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부
 * @property createdAt 생성 일자
 */
data class MyThoughtDto(
    val thoughtId: Long,
    val content: String?,
    val isHidden: Boolean,
    val createdAt: Long,
)

fun MyThought.toDto(): MyThoughtDto = MyThoughtDto(
    thoughtId = id.value,
    content = content?.value,
    isHidden = isHidden,
    createdAt = createdAt,
)
