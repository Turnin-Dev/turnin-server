package com.turnin.domain.userKeyword.application.usecase

import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.domain.userKeyword.exception.UserKeywordException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.assertThrows

class UpdateThoughtEnabledUseCaseTest {
    private val userKeywordRepository = mockk<UserKeywordRepository>()
    private val usecase = UpdateThoughtEnabledUseCase(userKeywordRepository)

    @Test
    fun `요청한 게시물의 생각 받기 여부를 변경한다`() = runTest {
        // given
        coEvery { userKeywordRepository.updateThoughtEnabled(UserId(1L), UserKeywordId(3L), false) } returns true

        // when
        usecase(UserId(1L), 3L, false)

        // then
        coVerify(exactly = 1) {
            userKeywordRepository.updateThoughtEnabled(UserId(1L), UserKeywordId(3L), false)
        }
    }

    @Test
    fun `변경할 게시물이 없으면 수정 실패 예외가 발생한다`() = runTest {
        // given
        coEvery { userKeywordRepository.updateThoughtEnabled(UserId(1L), UserKeywordId(3L), false) } returns false

        // when, then
        assertThrows<UserKeywordException.UpdateFailed> {
            usecase(UserId(1L), 3L, false)
        }
    }
}
