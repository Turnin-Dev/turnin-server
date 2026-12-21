package com.turnin.domain.userKeyword.application.usecase

import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.userKeyword.application.dto.UserKeywordPatchDto
import com.turnin.domain.userKeyword.domain.model.Description
import com.turnin.domain.userKeyword.domain.model.UserKeywordPatch
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.domain.userKeyword.exception.UserKeywordException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class UpdateUserKeywordUseCaseTest {
    private val userKeywordRepository = mockk<UserKeywordRepository>()
    private val usecase = UpdateUserKeywordUseCase(userKeywordRepository)

    @Test
    fun `본인 게시물의 내용을 수정한다`() = runTest {
        // given
        val expectedPatch = UserKeywordPatch(UserKeywordId(1L), Description("newDescription"))
        coEvery { userKeywordRepository.update(UserId(1L), expectedPatch) } returns true

        // when
        usecase(1L, UserKeywordPatchDto(userKeywordId = 1L, description = "newDescription"))

        // then
        coVerify(exactly = 1) { userKeywordRepository.update(UserId(1L), expectedPatch) }
    }

    @Test
    fun `수정된 게시물이 없으면 수정 실패 예외가 발생한다`() = runTest {
        // given
        coEvery { userKeywordRepository.update(UserId(1L), any()) } returns false

        // when, then
        assertFailsWith<UserKeywordException.UpdateFailed> {
            usecase(1L, UserKeywordPatchDto(userKeywordId = 1L, description = "newDescription"))
        }
    }
}
