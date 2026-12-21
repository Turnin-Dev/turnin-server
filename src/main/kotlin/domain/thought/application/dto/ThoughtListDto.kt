package com.turnin.domain.thought.application.dto

/**
 * 생각 목록 DTO
 *
 * @property items 생각 목록 (최신순, 내 생각 제외)
 * @property nextCursor 다음 커서, 다음 페이지가 없으면 `null`
 * @property myThought 내가 이 게시물에 남긴 생각 (첫 페이지에서만 제공, 남긴 생각이 없거나 첫 페이지가 아니면 `null`)
 */
data class ThoughtListDto(
    val items: List<ThoughtDetailDto>,
    val nextCursor: Long?,
    val myThought: MyThoughtDto?,
)
