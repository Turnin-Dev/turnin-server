package com.turnin.domain.thought.application.usecase

import com.turnin.common.model.KeywordName
import com.turnin.common.model.UserName
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.ThoughtIdValidationException
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.application.dto.ThoughtAuthorDto
import com.turnin.domain.thought.application.dto.WrittenThoughtDto
import com.turnin.domain.thought.application.dto.WrittenThoughtTargetDto
import com.turnin.domain.thought.domain.model.ThoughtAuthor
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.WrittenThought
import com.turnin.domain.thought.domain.model.WrittenThoughtTarget
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class GetWrittenThoughtsUseCaseTest {
    private val thoughtRepository = mockk<ThoughtRepository>()
    private val usecase = GetWrittenThoughtsUseCase(thoughtRepository)

    @Test
    fun `커서가 0 이하이면 검증 예외가 발생한다`() = runTest {
        // when, then
        assertFailsWith<ThoughtIdValidationException> {
            usecase(UserId(2L), 0L, 10)
        }
    }

    @Test
    fun `내가 남긴 생각을 커서 이전부터 페이지 크기보다 한 개 더 조회한다`() = runTest {
        // given
        coEvery { thoughtRepository.findWritten(UserId(2L), ThoughtId(20L), 11) } returns emptyList()

        // when
        usecase(UserId(2L), 20L, 10)

        // then
        coVerify(exactly = 1) { thoughtRepository.findWritten(UserId(2L), ThoughtId(20L), 11) }
    }

    @Test
    fun `페이지 크기보다 많이 조회되면 페이지 크기만큼 반환하고 마지막 생각 ID를 다음 커서로 반환한다`() = runTest {
        // given
        coEvery {
            thoughtRepository.findWritten(UserId(2L), null, 3)
        } returns listOf(writtenThought(30L), writtenThought(20L), writtenThought(10L))

        // when
        val result = usecase(UserId(2L), null, 2)

        // then
        assertEquals(listOf(30L, 20L), result.items.map { it.thoughtId })
        assertEquals(20L, result.nextCursor)
    }

    @Test
    fun `페이지 크기 이하로 조회되면 전부 반환하고 다음 커서는 null이다`() = runTest {
        // given
        coEvery {
            thoughtRepository.findWritten(UserId(2L), null, 3)
        } returns listOf(writtenThought(30L), writtenThought(20L))

        // when
        val result = usecase(UserId(2L), null, 2)

        // then
        assertEquals(listOf(30L, 20L), result.items.map { it.thoughtId })
        assertNull(result.nextCursor)
    }

    @Test
    fun `게시물을 볼 수 있는 생각은 키워드와 게시물 정보를 함께 반환한다`() = runTest {
        // given
        coEvery { thoughtRepository.findWritten(UserId(2L), null, 11) } returns listOf(
            WrittenThought(
                id = ThoughtId(5L),
                keywordName = KeywordName("용기"),
                content = ThoughtContent("생각"),
                isHidden = false,
                createdAt = 1000L,
                target = WrittenThoughtTarget(
                    userKeywordId = UserKeywordId(3L),
                    owner = ThoughtAuthor(UserId(1L), UserName("작성자"), profileImageUrl = "https://image.com/a.jpg"),
                ),
            ),
        )

        // when
        val result = usecase(UserId(2L), null, 10)

        // then
        val expected = WrittenThoughtDto(
            thoughtId = 5L,
            keywordName = "용기",
            content = "생각",
            isHidden = false,
            createdAt = 1000L,
            target = WrittenThoughtTargetDto(
                userKeywordId = 3L,
                owner = ThoughtAuthorDto(userId = 1L, userName = "작성자", profileImageUrl = "https://image.com/a.jpg"),
            ),
        )
        assertEquals(listOf(expected), result.items)
    }

    @Test
    fun `게시물을 볼 수 없고 숨김 처리된 생각은 본문과 게시물 정보 없이 키워드와 함께 반환한다`() = runTest {
        // given
        coEvery { thoughtRepository.findWritten(UserId(2L), null, 11) } returns listOf(
            WrittenThought(
                id = ThoughtId(5L),
                keywordName = KeywordName("용기"),
                content = null,
                isHidden = true,
                createdAt = 1000L,
                target = null,
            ),
        )

        // when
        val result = usecase(UserId(2L), null, 10)

        // then
        val expected = WrittenThoughtDto(
            thoughtId = 5L,
            keywordName = "용기",
            content = null,
            isHidden = true,
            createdAt = 1000L,
            target = null,
        )
        assertEquals(listOf(expected), result.items)
    }

    private fun writtenThought(thoughtId: Long) = WrittenThought(
        id = ThoughtId(thoughtId),
        keywordName = KeywordName("keyword"),
        content = ThoughtContent("생각"),
        isHidden = false,
        createdAt = 1000L,
        target = null,
    )
}
