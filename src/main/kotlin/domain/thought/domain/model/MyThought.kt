package com.turnin.domain.thought.domain.model

import com.turnin.common.model.id.ThoughtId

/**
 * 내가 게시물에 남긴 생각
 *
 * 신고 누적으로 숨김 처리된 경우 본문을 제공하지 않는다.
 *
 * @property id 생각 ID
 * @property content 생각 내용 (숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부
 * @property createdAt 생성 일자
 */
data class MyThought(
    val id: ThoughtId,
    val content: ThoughtContent?,
    val isHidden: Boolean,
    val createdAt: Long,
)
