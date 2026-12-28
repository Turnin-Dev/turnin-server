package com.turnin.domain.thought.application.usecase

import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.ThoughtIdValidationException
import com.turnin.common.model.id.UserId
import com.turnin.domain.thought.domain.model.ThoughtDeleteTarget
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException
import com.turnin.util.db.TestDatabaseFactory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before

class DeleteThoughtUseCaseTest {
    private val thoughtRepository = mockk<ThoughtRepository>()
    private val usecase = DeleteThoughtUseCase(thoughtRepository)

    @Before
    fun setUp() {
        TestDatabaseFactory.init()
    }

    @After
    fun tearDown() {
        TestDatabaseFactory.cleanUp()
    }

    @Test
    fun `생각 ID가 0 이하이면 검증 예외가 발생한다`() = runTest {
        // when, then
        assertFailsWith<ThoughtIdValidationException> {
            usecase(UserId(2L), 0L)
        }
    }

    @Test
    fun `생각이 없거나 숨김 처리되었으면 생각 없음 예외가 발생하고 삭제하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns null

        // when, then
        assertFailsWith<ThoughtException.ThoughtNotFound> {
            usecase(UserId(2L), 10L)
        }
        coVerify(exactly = 0) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `생각 작성자도 게시물 작성자도 아니면 생각 없음 예외가 발생하고 삭제하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = UserId(1L))

        // when, then
        assertFailsWith<ThoughtException.ThoughtNotFound> {
            usecase(UserId(3L), 10L)
        }
        coVerify(exactly = 0) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `생각 작성자가 요청하면 생각을 삭제한다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = UserId(1L))
        coEvery { thoughtRepository.delete(ThoughtId(10L)) } returns true

        // when
        usecase(UserId(2L), 10L)

        // then
        coVerify(exactly = 1) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `게시물 작성자가 요청하면 생각을 삭제한다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = UserId(1L))
        coEvery { thoughtRepository.delete(ThoughtId(10L)) } returns true

        // when
        usecase(UserId(1L), 10L)

        // then
        coVerify(exactly = 1) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `게시물을 볼 수 없어도 생각 작성자가 요청하면 생각을 삭제한다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = null)
        coEvery { thoughtRepository.delete(ThoughtId(10L)) } returns true

        // when
        usecase(UserId(2L), 10L)

        // then
        coVerify(exactly = 1) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `게시물을 볼 수 없으면 생각 작성자가 아닌 사용자는 생각 없음 예외가 발생하고 삭제하지 않는다`() = runTest {
        // given: 게시물 작성자였더라도 게시물이 삭제되었거나 숨김 처리되면 게시물 작성자 정보가 없다.
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = null)

        // when, then
        assertFailsWith<ThoughtException.ThoughtNotFound> {
            usecase(UserId(1L), 10L)
        }
        coVerify(exactly = 0) { thoughtRepository.delete(ThoughtId(10L)) }
    }

    @Test
    fun `삭제 도중 숨김 처리되거나 먼저 삭제되어 삭제하지 못하면 생각 없음 예외가 발생한다`() = runTest {
        // given
        coEvery { thoughtRepository.findDeleteTarget(ThoughtId(10L)) } returns
            ThoughtDeleteTarget(ThoughtId(10L), authorId = UserId(2L), userKeywordOwnerId = UserId(1L))
        coEvery { thoughtRepository.delete(ThoughtId(10L)) } returns false

        // when, then
        assertFailsWith<ThoughtException.ThoughtNotFound> {
            usecase(UserId(2L), 10L)
        }
    }
}
