package com.turnin.domain.thought.application.usecase

import com.turnin.common.db.DatabaseException
import com.turnin.common.firebase.RefDataKey
import com.turnin.common.model.KeywordName
import com.turnin.common.model.NotificationType
import com.turnin.common.model.UserName
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.common.model.id.UserKeywordIdValidationException
import com.turnin.domain.thought.application.dto.ThoughtDto
import com.turnin.domain.thought.domain.message.ThoughtNotificationMessage
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtContentValidationException
import com.turnin.domain.thought.domain.model.ThoughtNotificationCommand
import com.turnin.domain.thought.domain.model.ThoughtTarget
import com.turnin.domain.thought.domain.provider.NotificationProvider
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.thought.domain.provider.UserProvider
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException
import com.turnin.util.db.TestDatabaseFactory
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.jupiter.api.assertThrows

@OptIn(ExperimentalCoroutinesApi::class)
class CreateThoughtUseCaseTest {
    private val thoughtRepository = mockk<ThoughtRepository>()
    private val userKeywordProvider = mockk<UserKeywordProvider>()
    private val userProvider = mockk<UserProvider>()
    private val notificationProvider = mockk<NotificationProvider>()

    // 알림 전송 코루틴은 advanceUntilIdle() 호출 시에만 실행된다.
    private val applicationScope = TestScope()
    private val usecase = CreateThoughtUseCase(
        thoughtRepository,
        userKeywordProvider,
        userProvider,
        notificationProvider,
        applicationScope,
    )

    @Before
    fun setUp() {
        TestDatabaseFactory.init()
    }

    @After
    fun tearDown() {
        TestDatabaseFactory.cleanUp()
    }

    @Test
    fun `타인의 게시물에 생각을 남기면 저장하고 생성된 생각을 반환한다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns TestTarget
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } returns Thought(
            id = ThoughtId(10L),
            userKeywordId = UserKeywordId(3L),
            authorId = UserId(1L),
            content = ThoughtContent("생각 내용"),
            createdAt = 1000L,
        )

        // when
        val result = usecase(UserId(1L), 3L, "생각 내용")

        // then
        val expected = ThoughtDto(
            id = 10L,
            userKeywordId = 3L,
            authorId = 1L,
            content = "생각 내용",
            createdAt = 1000L,
        )
        assertEquals(expected, result)
    }

    @Test
    fun `게시물을 조회할 수 없으면 게시물 없음 예외가 발생하고 저장과 알림 전송을 하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns null

        // when, then
        assertThrows<ThoughtException.UserKeywordNotFound> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
        applicationScope.advanceUntilIdle()
        coVerify(exactly = 0) {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        }
        coVerify(exactly = 0) { notificationProvider.sendNotification(any()) }
    }

    @Test
    fun `게시물이나 작성자가 비활성 상태면 게시물 없음 예외가 발생하고 저장하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns false

        // when, then
        assertThrows<ThoughtException.UserKeywordNotFound> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
        coVerify(exactly = 0) {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        }
    }

    @Test
    fun `본인 게시물에 생각을 남기면 예외가 발생하고 저장하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery {
            userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L))
        } returns TestTarget.copy(ownerId = UserId(1L))

        // when, then
        assertThrows<ThoughtException.CannotWriteOnOwnUserKeyword> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
        coVerify(exactly = 0) {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        }
    }

    @Test
    fun `생각 받기가 꺼진 게시물에 생각을 남기면 예외가 발생하고 저장하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery {
            userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L))
        } returns TestTarget.copy(thoughtEnabled = false)

        // when, then
        assertThrows<ThoughtException.ThoughtDisabled> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
        coVerify(exactly = 0) {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        }
    }

    @Test
    fun `이미 생각을 남긴 게시물이면 중복 작성 예외가 발생하고 알림을 전송하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns TestTarget
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } throws DatabaseException.DuplicatedDataException(RuntimeException())
        coEvery { thoughtRepository.existsHidden(UserKeywordId(3L), UserId(1L)) } returns false

        // when, then
        assertThrows<ThoughtException.AlreadyWritten> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
        applicationScope.advanceUntilIdle()
        coVerify(exactly = 0) { notificationProvider.sendNotification(any()) }
    }

    @Test
    fun `남긴 생각이 숨김 처리된 게시물이면 재작성 불가 예외가 발생한다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns TestTarget
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } throws DatabaseException.DuplicatedDataException(RuntimeException())
        coEvery { thoughtRepository.existsHidden(UserKeywordId(3L), UserId(1L)) } returns true

        // when, then
        assertThrows<ThoughtException.HiddenThoughtExists> {
            usecase(UserId(1L), 3L, "생각 내용")
        }
    }

    @Test
    fun `생각 내용이 유효하지 않으면 유효성 검사 예외가 발생한다`() = runTest {
        // when, then
        assertThrows<ThoughtContentValidationException> {
            usecase(UserId(1L), 3L, " ")
        }
    }

    @Test
    fun `게시물 ID가 0이면 유효성 검사 예외가 발생한다`() = runTest {
        // when, then
        assertThrows<UserKeywordIdValidationException> {
            usecase(UserId(1L), 0L, "생각 내용")
        }
    }

    @Test
    fun `생각 작성 시 게시물 작성자에게 게시물 상세로 이동하는 알림을 전송한다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery {
            userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L))
        } returns ThoughtTarget(ownerId = UserId(2L), keywordName = KeywordName("여행"), thoughtEnabled = true)
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } returns TestThought
        coEvery { userProvider.findUserName(UserId(1L)) } returns UserName("홍길동")
        val command = slot<ThoughtNotificationCommand>()
        coEvery { notificationProvider.sendNotification(capture(command)) } just Runs

        // when
        usecase(UserId(1L), 3L, "생각 내용")
        applicationScope.advanceUntilIdle()

        // then
        val expected = ThoughtNotificationCommand(
            receiverId = UserId(2L),
            notiType = NotificationType.THOUGHT,
            title = ThoughtNotificationMessage.TITLE,
            message = ThoughtNotificationMessage.message(authorName = "홍길동", keywordName = "여행"),
            refId = 3L,
            refType = "KEYWORD",
            refData = mapOf(RefDataKey.REF_OWNER_ID to "2"),
        )
        coVerify(exactly = 1) { notificationProvider.sendNotification(any()) }
        assertEquals(expected, command.captured)
    }

    @Test
    fun `생각 작성자 이름을 조회할 수 없으면 알림을 전송하지 않는다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns TestTarget
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } returns TestThought
        coEvery { userProvider.findUserName(UserId(1L)) } returns null

        // when
        usecase(UserId(1L), 3L, "생각 내용")
        applicationScope.advanceUntilIdle()

        // then
        coVerify(exactly = 0) { notificationProvider.sendNotification(any()) }
    }

    @Test
    fun `알림 전송 실패 시에도 생각 작성은 성공으로 처리한다`() = runTest {
        // given
        coEvery { thoughtRepository.lockActiveTarget(UserKeywordId(3L), UserId(1L)) } returns true
        coEvery { userKeywordProvider.findThoughtTarget(UserId(1L), UserKeywordId(3L)) } returns TestTarget
        coEvery {
            thoughtRepository.create(UserKeywordId(3L), UserId(1L), ThoughtContent("생각 내용"))
        } returns TestThought
        coEvery { userProvider.findUserName(UserId(1L)) } returns UserName("홍길동")
        coEvery { notificationProvider.sendNotification(any()) } throws RuntimeException("알림 전송 실패")

        // when
        val result = usecase(UserId(1L), 3L, "생각 내용")
        applicationScope.advanceUntilIdle()

        // then
        coVerify(exactly = 1) { notificationProvider.sendNotification(any()) }
        assertEquals(10L, result.id)
    }

    companion object {
        private val TestTarget = ThoughtTarget(
            ownerId = UserId(2L),
            keywordName = KeywordName("여행"),
            thoughtEnabled = true,
        )
        private val TestThought = Thought(
            id = ThoughtId(10L),
            userKeywordId = UserKeywordId(3L),
            authorId = UserId(1L),
            content = ThoughtContent("생각 내용"),
            createdAt = 1000L,
        )
    }
}
