package com.turnin.domain.thought.presentation.dto

import com.turnin.domain.thought.application.dto.ThoughtListDto
import kotlinx.serialization.Serializable

/**
 * 생각 목록 응답 바디
 *
 * @property items 생각 목록 (최신순, 내 생각 제외)
 * @property nextCursor 다음 커서, 다음 페이지가 없으면 `null`
 * @property myThought 내가 이 게시물에 남긴 생각 (첫 페이지에서만 제공, 남긴 생각이 없거나 첫 페이지가 아니면 `null`)
 */
@Serializable
data class ThoughtListResponse(
    val items: List<ThoughtDetailResponse>,
    val nextCursor: Long?,
    val myThought: MyThoughtResponse?,
) {
    companion object {
        val sample = ThoughtListResponse(
            items = listOf(
                ThoughtDetailResponse.sample.copy(thoughtId = 3),
                ThoughtDetailResponse.sample,
            ),
            nextCursor = 2L,
            myThought = MyThoughtResponse.sample,
        )
    }
}

fun ThoughtListDto.toResponse() = ThoughtListResponse(
    items = items.map { it.toResponse() },
    nextCursor = nextCursor,
    myThought = myThought?.toResponse(),
)
