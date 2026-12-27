package com.turnin.domain.thought.application.dto

import com.turnin.common.model.id.UserId

/**
 * 신고 대상 생각 DTO
 *
 * @property authorId 생각 작성자 ID
 * @property content 생각 내용
 */
data class ReportableThoughtDto(
    val authorId: UserId,
    val content: String,
)
