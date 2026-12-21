package com.turnin.domain.thought.application.usecase

import com.turnin.common.db.schema.KeywordEntity
import com.turnin.common.db.schema.ReportReasons
import com.turnin.common.db.schema.Reports
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserEntity
import com.turnin.common.db.schema.UserKeywordEntity
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.model.Role
import com.turnin.common.model.SocialLoginProvider
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.account.application.DeleteAccountUseCase
import com.turnin.domain.announcement.application.provider.AnnouncementDeletionSupportApi
import com.turnin.domain.announcement.infrastructure.repository.AnnouncementRepositoryImpl
import com.turnin.domain.auth.application.provider.AuthDeletionSupportApi
import com.turnin.domain.auth.infrastructure.repository.impl.RefreshTokenRepositoryImpl
import com.turnin.domain.block.application.provider.BlockDeletionSupportApi
import com.turnin.domain.block.infrastructure.repository.BlockRepositoryImpl
import com.turnin.domain.discover.util.TestVectorFixture
import com.turnin.domain.discover.util.TestVectorFixture.toPgVectorString
import com.turnin.domain.friend.application.provider.FriendDeletionSupportApi
import com.turnin.domain.friend.infrastructure.repository.FriendRepositoryImpl
import com.turnin.domain.notification.application.provider.NotificationDeletionSupportApi
import com.turnin.domain.notification.infrastructure.repository.FcmTokenRepositoryImpl
import com.turnin.domain.notification.infrastructure.repository.NotificationRepositoryImpl
import com.turnin.domain.pingPong.application.provider.PingPongDeletionSupportApi
import com.turnin.domain.pingPong.infrastructure.repository.PingPongRepositoryImpl
import com.turnin.domain.thought.application.provider.ThoughtDeletionSupportApi
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.exception.ThoughtException
import com.turnin.domain.thought.infrastructure.provider.UserKeywordProviderImpl
import com.turnin.domain.thought.infrastructure.repository.ThoughtRepositoryImpl
import com.turnin.domain.user.application.provider.UserDeletionSupportApi
import com.turnin.domain.user.infrastructure.repository.impl.UserRepositoryImpl
import com.turnin.domain.userKeyword.application.provider.UserKeywordDeletionSupportApi
import com.turnin.domain.userKeyword.application.provider.UserKeywordProviderApi
import com.turnin.domain.userKeyword.infrastructure.repository.impl.UserKeywordRepositoryImpl
import com.turnin.util.db.PostgresRule
import io.mockk.mockk
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.junit.Rule
import org.junit.Test

/**
 * 생각 작성과 탈퇴/게시물 삭제가 동시에 실행되는 경우를, 행 잠금(FOR SHARE)이 동작하는 실제 PostgreSQL에서 검증한다.
 */
class CreateThoughtUseCaseIntegrationTest {
    @get:Rule
    val dbRule = PostgresRule()

    private val thoughtRepository = ThoughtRepositoryImpl()
    private val userKeywordRepository = UserKeywordRepositoryImpl()

    // 알림 전송 코루틴은 실행하지 않는다.
    private val usecase = CreateThoughtUseCase(
        thoughtRepository = thoughtRepository,
        userKeywordProvider = UserKeywordProviderImpl(UserKeywordProviderApi(userKeywordRepository)),
        userProvider = mockk(),
        notificationProvider = mockk(),
        applicationScope = TestScope(),
    )
    private val deleteAccountUseCase = DeleteAccountUseCase(
        authDeletionSupportApi = AuthDeletionSupportApi(RefreshTokenRepositoryImpl()),
        userDeletionSupportApi = UserDeletionSupportApi(UserRepositoryImpl()),
        friendDeletionSupportApi = FriendDeletionSupportApi(FriendRepositoryImpl()),
        blockDeletionSupportApi = BlockDeletionSupportApi(BlockRepositoryImpl()),
        userKeywordDeletionSupportApi = UserKeywordDeletionSupportApi(userKeywordRepository),
        fileDeletionSupportApi = mockk(),
        notificationDeletionSupportApi = NotificationDeletionSupportApi(
            NotificationRepositoryImpl(),
            FcmTokenRepositoryImpl(),
        ),
        pingPongDeletionSupportApi = PingPongDeletionSupportApi(PingPongRepositoryImpl()),
        thoughtDeletionSupportApi = ThoughtDeletionSupportApi(thoughtRepository),
        announcementDeletionSupportApi = AnnouncementDeletionSupportApi(AnnouncementRepositoryImpl()),
    )

    @Test
    fun `신고된 게시물 삭제가 먼저 진행 중이면 생각 작성은 대기 후 게시물 없음 예외로 끝난다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)

        // when
        val creation = newSuspendedTransaction {
            userKeywordRepository.softDelete(ownerId, userKeywordId)
            thoughtRepository.deleteAllByUserKeywordId(userKeywordId)

            runInOtherThread { usecase(authorId, userKeywordId.value, "생각") }.also { awaitLockWaiting(it) }
        }.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        // then
        assertIs<ThoughtException.UserKeywordNotFound>(creation.exceptionOrNull())
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `작성자의 탈퇴가 먼저 진행 중이면 생각 작성은 대기 후 게시물 없음 예외로 끝난다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)

        // when
        val creation = newSuspendedTransaction {
            deleteAccountUseCase(authorId.value)

            runInOtherThread { usecase(authorId, userKeywordId.value, "생각") }.also { awaitLockWaiting(it) }
        }.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        // then
        assertIs<ThoughtException.UserKeywordNotFound>(creation.exceptionOrNull())
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `생각 작성이 먼저 진행 중이면 작성자의 탈퇴는 대기 후 해당 생각까지 삭제한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)

        // when
        val withdrawal = newSuspendedTransaction {
            thoughtRepository.lockActiveTarget(userKeywordId, authorId)
            thoughtRepository.create(userKeywordId, authorId, ThoughtContent("생각"))

            runInOtherThread { deleteAccountUseCase(authorId.value) }.also { awaitLockWaiting(it) }
        }.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        // then
        assertTrue(withdrawal.isSuccess)
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `생각 작성이 먼저 진행 중이면 신고된 게시물 소유자의 탈퇴는 대기 후 해당 생각까지 삭제한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)
        insertReport(reporterId = authorId, userKeywordId = userKeywordId)

        // when
        val withdrawal = newSuspendedTransaction {
            thoughtRepository.lockActiveTarget(userKeywordId, authorId)
            thoughtRepository.create(userKeywordId, authorId, ThoughtContent("생각"))

            runInOtherThread { deleteAccountUseCase(ownerId.value) }.also { awaitLockWaiting(it) }
        }.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        // then
        assertTrue(withdrawal.isSuccess)
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `같은 게시물에 다른 사용자가 생각을 작성 중이어도 대기 없이 작성한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val firstAuthorId = insertUserAndReturnId("2")
        val secondAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)

        // when: 첫 번째 작성의 트랜잭션이 끝나기 전에 두 번째 작성이 완료되어야 한다.
        val secondCreation = newSuspendedTransaction {
            thoughtRepository.lockActiveTarget(userKeywordId, firstAuthorId)
            thoughtRepository.create(userKeywordId, firstAuthorId, ThoughtContent("생각"))

            runInOtherThread { usecase(secondAuthorId, userKeywordId.value, "생각") }
                .get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        }

        // then
        assertTrue(secondCreation.isSuccess)
        assertEquals(2L, countThoughts())
    }

    @Test
    fun `이미 생각을 남긴 게시물에 다시 작성하면 중복 작성 예외가 발생한다`() = runTest {
        // given: 저장에 실패한 PostgreSQL 트랜잭션에서는 조회할 수 없으므로, 숨김 여부 조회까지 정상 동작하는지 확인한다.
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId)
        usecase(authorId, userKeywordId.value, "생각")

        // when
        val result = runInOtherThread { usecase(authorId, userKeywordId.value, "다른 생각") }
            .get(TIMEOUT_SECONDS, TimeUnit.SECONDS)

        // then
        assertIs<ThoughtException.AlreadyWritten>(result.exceptionOrNull())
        assertEquals(1L, countThoughts())
    }

    /** 별도 스레드의 새 트랜잭션(별도 커넥션)에서 실행한다. */
    private fun <T> runInOtherThread(block: suspend () -> T): CompletableFuture<Result<T>> =
        CompletableFuture.supplyAsync {
            runCatching { runBlocking { block() } }
        }

    /** 다른 트랜잭션이 실제로 잠금을 기다리는 상태가 될 때까지 확인한다. 대기하지 않고 끝나면 실패한다. */
    private fun Transaction.awaitLockWaiting(future: CompletableFuture<*>) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS)
        while (!isAnyLockWaiting()) {
            check(!future.isDone) { "잠금을 기다리지 않고 끝났습니다: ${future.get()}" }
            check(System.nanoTime() < deadline) { "잠금 대기가 발생하지 않았습니다." }
            Thread.sleep(10)
        }
    }

    private fun Transaction.isAnyLockWaiting(): Boolean =
        exec("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)") { rs ->
            rs.next()
            rs.getBoolean(1)
        } ?: false

    private suspend fun countThoughts(): Long = dbRule.dbQuery {
        Thoughts.selectAll().count()
    }

    private suspend fun insertReport(reporterId: UserId, userKeywordId: UserKeywordId) = dbRule.dbQuery {
        Reports.insert {
            it[Reports.reporterId] = EntityID(reporterId.value, Users)
            it[reportedUserKeywordId] = EntityID(userKeywordId.value, UserKeywords)
            it[reasonId] = EntityID(1L, ReportReasons)
        }
    }

    private suspend fun insertUserAndReturnId(uniqueValue: String): UserId = dbRule.dbQuery {
        val savedUser = UserEntity.new {
            this.role = Role.USER
            this.provider = SocialLoginProvider.GOOGLE
            this.providerId = "pid$uniqueValue"
            this.displayId = "did$uniqueValue"
            this.name = "honggd"
            this.introduce = "hello"
            this.isActive = true
            this.lastLoginAt = Instant.now()
        }

        UserId(savedUser.id.value)
    }

    private suspend fun insertUserKeywordAndReturnId(userId: UserId): UserKeywordId = dbRule.dbQuery {
        val savedKeyword = KeywordEntity.new {
            this.keyword = "keyword"
            this.embedding = TestVectorFixture.orthogonalVector().toPgVectorString()
            this.createdBy = EntityID(userId.value, Users)
        }
        val savedUserKeyword = UserKeywordEntity.new {
            this.userId = EntityID(userId.value, Users)
            this.keywordId = savedKeyword.id
            this.description = "description"
            this.isActive = true
        }

        UserKeywordId(savedUserKeyword.id.value)
    }

    companion object {
        private const val TIMEOUT_SECONDS = 10L
    }
}
