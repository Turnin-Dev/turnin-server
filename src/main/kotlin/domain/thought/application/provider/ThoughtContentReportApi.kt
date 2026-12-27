package com.turnin.domain.thought.application.provider

import com.turnin.common.model.id.ThoughtId
import com.turnin.domain.thought.application.dto.ReportableThoughtDto
import com.turnin.domain.thought.domain.repository.ThoughtRepository

/**
 * 외부(콘텐츠 신고)에 제공할 Thought API
 */
class ThoughtContentReportApi(private val thoughtRepository: ThoughtRepository) {
    /**
     * 노출 중인 생각을 신고 대상 정보로 조회한다.
     *
     * @param thoughtId 생각 ID
     *
     * @return 노출 중인 생각이 있다면 [ReportableThoughtDto]를 반환하고, 없거나 숨김 처리되었다면 `null`을 반환한다.
     */
    suspend fun findVisible(thoughtId: ThoughtId): ReportableThoughtDto? =
        thoughtRepository.findVisibleById(thoughtId)?.let {
            ReportableThoughtDto(authorId = it.authorId, content = it.content.value)
        }

    /**
     * 생각을 숨김 처리한다.
     *
     * @param thoughtId 생각 ID
     */
    suspend fun hide(thoughtId: ThoughtId) {
        thoughtRepository.hide(thoughtId)
    }
}
