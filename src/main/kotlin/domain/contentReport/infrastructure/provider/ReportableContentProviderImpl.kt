package com.turnin.domain.contentReport.infrastructure.provider

import com.turnin.common.model.ContentReportType
import com.turnin.common.model.id.PingPongAnswerId
import com.turnin.common.model.id.PingPongId
import com.turnin.common.model.id.ThoughtId
import com.turnin.domain.contentReport.domain.model.ReportableContent
import com.turnin.domain.contentReport.domain.provider.ReportableContentProvider
import com.turnin.domain.pingPong.application.dto.ReportablePingPongContentDto
import com.turnin.domain.pingPong.application.provider.PingPongContentReportApi
import com.turnin.domain.thought.application.dto.ReportableThoughtDto
import com.turnin.domain.thought.application.provider.ThoughtContentReportApi

class ReportableContentProviderImpl(
    private val pingPongContentReportApi: PingPongContentReportApi,
    private val thoughtContentReportApi: ThoughtContentReportApi,
) : ReportableContentProvider {
    override suspend fun findVisible(
        contentType: ContentReportType,
        contentId: Long,
    ): ReportableContent? =
        when (contentType) {
            ContentReportType.PING_PONG_QUESTION -> {
                pingPongContentReportApi.findVisiblePingPong(PingPongId(contentId))?.toReportableContent()
            }
            ContentReportType.PING_PONG_ANSWER -> {
                pingPongContentReportApi.findVisibleAnswer(PingPongAnswerId(contentId))?.toReportableContent()
            }
            ContentReportType.THOUGHT -> {
                thoughtContentReportApi.findVisible(ThoughtId(contentId))?.toReportableContent()
            }
        }

    override suspend fun hide(
        contentType: ContentReportType,
        contentId: Long,
    ) {
        when (contentType) {
            ContentReportType.PING_PONG_QUESTION -> pingPongContentReportApi.hideQuestion(PingPongId(contentId))
            ContentReportType.PING_PONG_ANSWER -> pingPongContentReportApi.hideAnswer(PingPongAnswerId(contentId))
            ContentReportType.THOUGHT -> thoughtContentReportApi.hide(ThoughtId(contentId))
        }
    }

    private fun ReportablePingPongContentDto.toReportableContent(): ReportableContent =
        ReportableContent(authorId = authorId, snapshot = content)

    private fun ReportableThoughtDto.toReportableContent(): ReportableContent =
        ReportableContent(authorId = authorId, snapshot = content)
}
