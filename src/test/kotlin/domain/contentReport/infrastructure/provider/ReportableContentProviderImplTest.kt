package com.turnin.domain.contentReport.infrastructure.provider

import com.turnin.common.model.ContentReportType
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.ThoughtIdValidationException
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.contentReport.domain.model.ReportableContent
import com.turnin.domain.thought.application.provider.ThoughtContentReportApi
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.assertThrows

class ReportableContentProviderImplTest {
    private val thoughtRepository = mockk<ThoughtRepository>()
    private val provider = ReportableContentProviderImpl(
        ThoughtContentReportApi(thoughtRepository),
    )

    @Test
    fun `핑퐁 질문 조회 시 제거된 기능이므로 null을 반환한다`() = runTest {
        // when
        val result = provider.findVisible(ContentReportType.PING_PONG_QUESTION, 10L)

        // then
        assertNull(result)
    }

    @Test
    fun `핑퐁 답변 조회 시 제거된 기능이므로 null을 반환한다`() = runTest {
        // when
        val result = provider.findVisible(ContentReportType.PING_PONG_ANSWER, 20L)

        // then
        assertNull(result)
    }

    @Test
    fun `핑퐁 질문 숨김 처리 시 아무것도 숨기지 않는다`() = runTest {
        // when
        provider.hide(ContentReportType.PING_PONG_QUESTION, 10L)

        // then
        coVerify(exactly = 0) { thoughtRepository.hide(ThoughtId(10L)) }
    }

    @Test
    fun `핑퐁 답변 숨김 처리 시 아무것도 숨기지 않는다`() = runTest {
        // when
        provider.hide(ContentReportType.PING_PONG_ANSWER, 20L)

        // then
        coVerify(exactly = 0) { thoughtRepository.hide(ThoughtId(20L)) }
    }

    @Test
    fun `생각 조회 시 생각 작성자를 작성자로, 생각 내용을 스냅샷으로 반환한다`() = runTest {
        // given
        coEvery { thoughtRepository.findReportTarget(ThoughtId(30L)) } returns Thought(
            id = ThoughtId(30L),
            userKeywordId = UserKeywordId(3L),
            authorId = UserId(4L),
            content = ThoughtContent("생각 내용"),
            createdAt = 3000L,
        )

        // when
        val result = provider.findVisible(ContentReportType.THOUGHT, 30L)

        // then
        assertEquals(ReportableContent(authorId = UserId(4L), snapshot = "생각 내용"), result)
    }

    @Test
    fun `생각 조회 시 생각이 없으면 null을 반환한다`() = runTest {
        // given
        coEvery { thoughtRepository.findReportTarget(ThoughtId(30L)) } returns null

        // when
        val result = provider.findVisible(ContentReportType.THOUGHT, 30L)

        // then
        assertNull(result)
    }

    @Test
    fun `생각 숨김 처리 시 해당 생각을 숨김 처리한다`() = runTest {
        // given
        coEvery { thoughtRepository.hide(ThoughtId(30L)) } returns true

        // when
        provider.hide(ContentReportType.THOUGHT, 30L)

        // then
        coVerify(exactly = 1) { thoughtRepository.hide(ThoughtId(30L)) }
    }

    @Test
    fun `생각 ID가 0 이하이면 유효성 검사 예외가 발생한다`() = runTest {
        // given
        val invalidContentId = 0L

        // when, then
        assertThrows<ThoughtIdValidationException> {
            provider.findVisible(ContentReportType.THOUGHT, invalidContentId)
        }
    }
}
