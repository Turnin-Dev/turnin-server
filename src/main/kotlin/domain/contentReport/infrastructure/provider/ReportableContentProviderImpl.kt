package com.turnin.domain.contentReport.infrastructure.provider

import com.turnin.common.model.ContentReportType
import com.turnin.common.model.id.ThoughtId
import com.turnin.domain.contentReport.domain.model.ReportableContent
import com.turnin.domain.contentReport.domain.provider.ReportableContentProvider
import com.turnin.domain.thought.application.dto.ReportableThoughtDto
import com.turnin.domain.thought.application.provider.ThoughtContentReportApi

class ReportableContentProviderImpl(
    private val thoughtContentReportApi: ThoughtContentReportApi,
) : ReportableContentProvider {
    override suspend fun findVisible(
        contentType: ContentReportType,
        contentId: Long,
    ): ReportableContent? =
        when (contentType) {
            // 핑퐁은 제거되어 신고할 콘텐츠가 없다. (지난 신고 기록 때문에 유형만 남김)
            ContentReportType.PING_PONG_QUESTION,
            ContentReportType.PING_PONG_ANSWER,
            -> null

            ContentReportType.THOUGHT -> {
                thoughtContentReportApi.findVisible(ThoughtId(contentId))?.toReportableContent()
            }
        }

    override suspend fun hide(
        contentType: ContentReportType,
        contentId: Long,
    ) {
        when (contentType) {
            // 핑퐁은 신고가 접수되지 않으므로 숨길 대상이 없다.
            ContentReportType.PING_PONG_QUESTION,
            ContentReportType.PING_PONG_ANSWER,
            -> Unit

            ContentReportType.THOUGHT -> thoughtContentReportApi.hide(ThoughtId(contentId))
        }
    }

    private fun ReportableThoughtDto.toReportableContent(): ReportableContent =
        ReportableContent(authorId = authorId, snapshot = content)
}
