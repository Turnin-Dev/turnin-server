package com.turnin.domain.userKeyword.application.usecase

import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.userKeyword.domain.provider.ReportProvider
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.util.db.TestDatabaseFactory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

class DeleteUserKeywordUseCaseTest {
    private val userKeywordRepository = mockk<UserKeywordRepository>()
    private val reportProvider = mockk<ReportProvider>()
    private lateinit var usecase: DeleteUserKeywordUseCase

    @Before
    fun setUp() {
        TestDatabaseFactory.init()

        usecase = DeleteUserKeywordUseCase(userKeywordRepository, reportProvider)
    }

    @After
    fun tearDown() {
        TestDatabaseFactory.cleanUp()
    }

    @Test
    fun `사용자 키워드 삭제 성공 테스트 - 해당 키워드가 신고 내역에 존재하면 Soft Delete를 수행한다`() = runTest {
        // given: 신고 내역에 존재하도록 설정
        coEvery { reportProvider.existsByUserKeywordId(TestUserKeywordId) } returns true
        coEvery { userKeywordRepository.softDelete(TestUserId, TestUserKeywordId) } returns true

        // when
        val result = usecase(TestUserId, TestUserKeywordId)

        // then: 삭제 결과는 성공, Soft Delete만 수행되어야 한다.
        assertTrue(result)
        coVerify(exactly = 1) { userKeywordRepository.softDelete(TestUserId, TestUserKeywordId) }
        coVerify(exactly = 0) { userKeywordRepository.delete(TestUserId, TestUserKeywordId) }
    }

    @Test
    fun `사용자 키워드 삭제 성공 테스트 - 해당 키워드가 신고 내역에 존재하지 않으면 Hard Delete를 수행한다`() = runTest {
        // given: 신고 내역에 존재하지 않도록 설정
        coEvery { reportProvider.existsByUserKeywordId(TestUserKeywordId) } returns false
        coEvery { userKeywordRepository.delete(TestUserId, TestUserKeywordId) } returns true

        // when
        val result = usecase(TestUserId, TestUserKeywordId)

        // then: 삭제 결과는 성공, Hard Delete만 수행되어야 한다.
        assertTrue(result)
        coVerify(exactly = 0) { userKeywordRepository.softDelete(TestUserId, TestUserKeywordId) }
        coVerify(exactly = 1) { userKeywordRepository.delete(TestUserId, TestUserKeywordId) }
    }

    @Test
    fun `신고 내역이 있는 게시물의 Soft Delete에 실패하면 false를 반환한다`() = runTest {
        // given: 본인 게시물이 아니거나 존재하지 않아 Soft Delete 되지 않는 경우
        coEvery { reportProvider.existsByUserKeywordId(TestUserKeywordId) } returns true
        coEvery { userKeywordRepository.softDelete(TestUserId, TestUserKeywordId) } returns false

        // when
        val result = usecase(TestUserId, TestUserKeywordId)

        // then
        assertFalse(result)
    }

    companion object {
        private val TestUserId = UserId(1)
        private val TestUserKeywordId = UserKeywordId(1)
    }
}
