package com.turnin.domain.thought.application.usecase

import com.turnin.common.model.KeywordName
import com.turnin.common.model.UserName
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.ThoughtIdValidationException
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.application.dto.MyThoughtDto
import com.turnin.domain.thought.domain.model.MyThought
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtAuthor
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtDetail
import com.turnin.domain.thought.domain.model.ThoughtTarget
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException
import com.turnin.util.db.TestDatabaseFactory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before

class GetThoughtsUseCaseTest {
    private val thoughtRepository = mockk<ThoughtRepository>()
    private val userKeywordProvider = mockk<UserKeywordProvider>()
    private val usecase = GetThoughtsUseCase(thoughtRepository, userKeywordProvider)

    @Before
    fun setUp() {
        TestDatabaseFactory.init()
    }

    @After
    fun tearDown() {
        TestDatabaseFactory.cleanUp()
    }

    @Test
    fun `게시물을 조회할 수 없으면 게시물 없음 예외가 발생한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns null

        // when, then
        assertFailsWith<ThoughtException.UserKeywordNotFound> {
            usecase(UserId(2L), 3L, null, 10)
        }
    }

    @Test
    fun `커서가 0 이하이면 검증 예외가 발생한다`() = runTest {
        // when, then
        assertFailsWith<ThoughtIdValidationException> {
            usecase(UserId(2L), 3L, 0L, 10)
        }
    }

    @Test
    fun `게시물 작성자가 아닌 사용자가 조회하면 차단 관계인 작성자를 제외하고 한 개 더 조회한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), null, 11, true)
        } returns emptyList()
        coEvery { thoughtRepository.findMine(UserKeywordId(3L), UserId(2L)) } returns null

        // when
        usecase(UserId(2L), 3L, null, 10)

        // then
        coVerify(exactly = 1) { thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), null, 11, true) }
    }

    @Test
    fun `게시물 작성자가 조회하면 차단 관계인 작성자의 생각도 포함한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(1L), UserKeywordId(3L), null, 11, false)
        } returns emptyList()
        coEvery { thoughtRepository.findMine(UserKeywordId(3L), UserId(1L)) } returns null

        // when
        usecase(UserId(1L), 3L, null, 10)

        // then
        coVerify(exactly = 1) { thoughtRepository.findVisibleDetails(UserId(1L), UserKeywordId(3L), null, 11, false) }
    }

    @Test
    fun `페이지 크기보다 많이 조회되면 페이지 크기만큼 반환하고 마지막 생각 ID를 다음 커서로 반환한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), null, 3, true)
        } returns listOf(detail(30L), detail(20L), detail(10L))
        coEvery { thoughtRepository.findMine(UserKeywordId(3L), UserId(2L)) } returns null

        // when
        val result = usecase(UserId(2L), 3L, null, 2)

        // then
        assertEquals(listOf(30L, 20L), result.items.map { it.thoughtId })
        assertEquals(20L, result.nextCursor)
    }

    @Test
    fun `페이지 크기 이하로 조회되면 전부 반환하고 다음 커서는 null이다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), null, 3, true)
        } returns listOf(detail(30L), detail(20L))
        coEvery { thoughtRepository.findMine(UserKeywordId(3L), UserId(2L)) } returns null

        // when
        val result = usecase(UserId(2L), 3L, null, 2)

        // then
        assertEquals(listOf(30L, 20L), result.items.map { it.thoughtId })
        assertNull(result.nextCursor)
    }

    @Test
    fun `첫 페이지 조회 시 내가 남긴 생각을 함께 반환한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), null, 11, true)
        } returns emptyList()
        coEvery {
            thoughtRepository.findMine(UserKeywordId(3L), UserId(2L))
        } returns MyThought(ThoughtId(5L), content = null, isHidden = true, createdAt = 1000L)

        // when
        val result = usecase(UserId(2L), 3L, null, 10)

        // then
        assertEquals(MyThoughtDto(thoughtId = 5L, content = null, isHidden = true, createdAt = 1000L), result.myThought)
    }

    @Test
    fun `다음 페이지 조회 시 내가 남긴 생각은 조회하지 않고 null을 반환한다`() = runTest {
        // given
        coEvery { userKeywordProvider.findThoughtTarget(UserId(2L), UserKeywordId(3L)) } returns targetOwnedBy(1L)
        coEvery {
            thoughtRepository.findVisibleDetails(UserId(2L), UserKeywordId(3L), ThoughtId(20L), 11, true)
        } returns emptyList()

        // when
        val result = usecase(UserId(2L), 3L, 20L, 10)

        // then
        assertNull(result.myThought)
        coVerify(exactly = 0) { thoughtRepository.findMine(UserKeywordId(3L), UserId(2L)) }
    }

    private fun targetOwnedBy(ownerId: Long) = ThoughtTarget(
        ownerId = UserId(ownerId),
        keywordName = KeywordName("keyword"),
        thoughtEnabled = true,
    )

    private fun detail(thoughtId: Long) = ThoughtDetail(
        thought = Thought(
            id = ThoughtId(thoughtId),
            userKeywordId = UserKeywordId(3L),
            authorId = UserId(4L),
            content = ThoughtContent("생각"),
            createdAt = 1000L,
        ),
        author = ThoughtAuthor(UserId(4L), UserName("작성자"), profileImageUrl = null),
    )
}
