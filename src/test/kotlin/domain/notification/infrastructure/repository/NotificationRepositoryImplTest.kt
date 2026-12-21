package com.turnin.domain.notification.infrastructure.repository

import com.turnin.common.db.schema.UserEntity
import com.turnin.common.db.suspendTransaction
import com.turnin.common.firebase.RefDataKey
import com.turnin.common.model.NotificationType
import com.turnin.common.model.Role
import com.turnin.common.model.SocialLoginProvider
import com.turnin.common.model.id.NotificationId
import com.turnin.common.model.id.UserId
import com.turnin.domain.notification.domain.model.NotificationCommand
import com.turnin.util.db.TestDatabaseFactory
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.sql.transactions.TransactionManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.jupiter.api.assertDoesNotThrow

class NotificationRepositoryImplTest {
    private val repository = NotificationRepositoryImpl()

    @Before
    fun setUp() {
        TestDatabaseFactory.init()
    }

    @After
    fun teardown() {
        TestDatabaseFactory.cleanUp()
    }

    // ======================== save ========================

    @Test
    fun `개인 알림 저장 성공`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        val command = NotificationCommand.personal(
            receiverId = userId,
            notiType = NotificationType.FRIEND_REQUEST,
            title = "친구 요청",
            message = "테스트 유저님이 친구 요청을 보냈어요.",
            imageUrl = null,
            refId = 1L,
            refType = "USER",
        )

        // when
        val result = repository.save(command)

        // then
        assertNotNull(result)
        assertEquals(userId.value, result.userId?.value)
        assertEquals(NotificationType.FRIEND_REQUEST, result.notiType)
        assertEquals("친구 요청", result.title)
        assertFalse(result.isRead)
        assertFalse(result.isBroadcast)
    }

    @Test
    fun `브로드캐스트 알림 저장 성공`() = runTest {
        // given
        val command = NotificationCommand.broadcast(
            notiType = NotificationType.NOTICE,
            title = "공지사항",
            message = "서비스 점검 안내입니다.",
        )

        // when
        val result = repository.save(command)

        // then
        assertNull(result.userId)
        assertTrue(result.isBroadcast)
        assertEquals(NotificationType.NOTICE, result.notiType)
    }

    @Test
    fun `title 이 null 인 알림 저장 성공`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        val command = NotificationCommand.personal(
            receiverId = userId,
            notiType = NotificationType.FRIEND_ACCEPT,
            title = null,
            message = "친구 요청이 수락됐어요.",
        )

        // when
        val result = repository.save(command)

        // then
        assertNull(result.title)
    }

    @Test
    fun `딥링크 부가 데이터와 함께 저장한 알림은 조회 시 같은 부가 데이터를 반환한다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.PING_PONG_ANSWER,
                title = "새 답변",
                message = "작성자 님이 질문에 답변했어요.",
                refId = 3L,
                refType = "KEYWORD",
                refData = mapOf(RefDataKey.REF_OWNER_ID to "34"),
            ),
        )

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 10)

        // then
        assertEquals(mapOf("ref_owner_id" to "34"), result.single().refData)
    }

    @Test
    fun `딥링크 부가 데이터 없이 저장한 알림은 조회 시 부가 데이터가 null이다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "친구 요청",
                message = "테스트 유저님이 친구 요청을 보냈어요.",
                refId = 2L,
                refType = "USER",
            ),
        )

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 10)

        // then
        assertNull(result.single().refData)
    }

    // ======================== findByUserId ========================

    @Test
    fun `알림 목록 최신순 조회 성공`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        repeat(3) {
            repository.save(
                NotificationCommand.personal(
                    receiverId = userId,
                    notiType = NotificationType.FRIEND_REQUEST,
                    title = "친구 요청 $it",
                    message = "message $it",
                ),
            )
        }

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 10)

        // then
        assertEquals(3, result.size)
        // 최신순 정렬 검증
        assertTrue(result.first().id.value > result.last().id.value)
    }

    @Test
    fun `브로드캐스트 알림도 함께 조회된다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "친구 요청",
                message = "message",
            ),
        )
        repository.save(
            NotificationCommand.broadcast(
                notiType = NotificationType.NOTICE,
                title = "공지",
                message = "공지 내용",
            ),
        )

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 10)

        // then
        assertEquals(2, result.size)
    }

    @Test
    fun `커서 기반 페이지네이션이 정상 동작한다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        val pageSize = 4
        repeat(5) {
            repository.save(
                NotificationCommand.personal(
                    receiverId = userId,
                    notiType = NotificationType.FRIEND_REQUEST,
                    title = "친구 요청 $it",
                    message = "message $it",
                ),
            )
        }

        // when: 첫 페이지
        val firstPage = repository.findByUserId(userId, cursor = null, size = pageSize)

        // 커서는 첫 페이지 마지막 데이터의 id
        val nextCursor = firstPage.last().id.value

        // when: 두 번째 페이지
        val secondPage = repository.findByUserId(
            userId,
            cursor = nextCursor,
            size = pageSize,
        )

        // then
        assertEquals(pageSize, firstPage.size)
        assertEquals(1, secondPage.size) // 남은 데이터 1개
        // 중복 없음 검증
        val firstPageIds = firstPage.map { it.id.value }.toSet()
        val secondPageIds = secondPage.map { it.id.value }.toSet()
        assertTrue(firstPageIds.intersect(secondPageIds).isEmpty())
    }

    @Test
    fun `서버가 모르는 유형의 알림이 섞여 있으면 해당 알림만 제외하고 페이지를 채워 반환한다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        val oldest = repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "제목",
                message = "본문",
            ),
        )
        val unknown = repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.FRIEND_ACCEPT,
                title = "제목",
                message = "본문",
            ),
        )
        val newest = repository.save(
            NotificationCommand.broadcast(
                notiType = NotificationType.NOTICE,
                title = "제목",
                message = "본문",
            ),
        )
        suspendTransaction {
            TransactionManager.current().exec(
                "UPDATE notification SET noti_type = 'UNKNOWN_TYPE' WHERE id = ${unknown.id.value}",
            )
        }

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 2)

        // then
        assertEquals(listOf(newest.id, oldest.id), result.map { it.id })
    }

    @Test
    fun `알림이 없으면 빈 리스트를 반환한다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")

        // when
        val result = repository.findByUserId(userId, cursor = null, size = 10)

        // then
        assertTrue(result.isEmpty())
    }

    // ======================== markAsRead ========================

    @Test
    fun `알림 읽음 처리 성공`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        val notification = repository.save(
            NotificationCommand.personal(
                receiverId = userId,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "친구 요청",
                message = "message",
            ),
        )
        assertFalse(notification.isRead)

        // when
        val result = repository.markAsRead(notification.id, userId)

        // then
        assertTrue(result)
        val notifications = repository.findByUserId(userId, cursor = null, size = 10)
        assertTrue(notifications.first().isRead)
    }

    @Test
    fun `존재하지 않는 알림 읽음 처리 시 false 반환`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")

        // when
        val result = repository.markAsRead(NotificationId(999L), userId)

        // then
        assertFalse(result)
    }

    @Test
    fun `다른 사용자의 알림은 읽음 처리할 수 없다`() = runTest {
        // given
        val userId1 = insertUserAndReturnId("1")
        val userId2 = insertUserAndReturnId("2")
        val notification = repository.save(
            NotificationCommand.personal(
                receiverId = userId1,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "친구 요청",
                message = "message",
            ),
        )

        // when: userId2 로 userId1 의 알림 읽음 처리 시도
        val result = repository.markAsRead(notification.id, userId2)

        // then
        assertFalse(result)
        val notifications = repository.findByUserId(userId1, cursor = null, size = 10)
        assertFalse(notifications.first().isRead) // userId1 의 알림은 그대로
    }

    // ======================== deleteAll ========================

    @Test
    fun `사용자의 모든 알림 삭제 성공`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")
        repeat(3) {
            repository.save(
                NotificationCommand.personal(
                    receiverId = userId,
                    notiType = NotificationType.FRIEND_REQUEST,
                    title = "친구 요청 $it",
                    message = "message $it",
                ),
            )
        }

        // when
        repository.deleteAll(userId)

        // then
        val result = repository.findByUserId(userId, cursor = null, size = 10)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `다른 사용자의 알림은 삭제되지 않는다`() = runTest {
        // given
        val userId1 = insertUserAndReturnId("1")
        val userId2 = insertUserAndReturnId("2")
        repeat(3) {
            repository.save(
                NotificationCommand.personal(
                    receiverId = userId1,
                    notiType = NotificationType.FRIEND_REQUEST,
                    title = "친구 요청 $it",
                    message = "message $it",
                ),
            )
        }
        repository.save(
            NotificationCommand.personal(
                receiverId = userId2,
                notiType = NotificationType.FRIEND_REQUEST,
                title = "친구 요청",
                message = "message",
            ),
        )

        // when
        repository.deleteAll(userId1)

        // then
        val result = repository.findByUserId(userId2, cursor = null, size = 10)
        assertEquals(1, result.size)
    }

    @Test
    fun `알림이 없는 사용자 삭제 시 예외가 발생하지 않는다`() = runTest {
        // given
        val userId = insertUserAndReturnId("1")

        // when & then
        assertDoesNotThrow {
            repository.deleteAll(userId)
        }
    }

    // ======================== helper ========================

    private suspend fun insertUserAndReturnId(uniqueValue: String): UserId =
        TestDatabaseFactory.dbQuery {
            val savedUser = UserEntity.new {
                this.role = Role.USER
                this.provider = SocialLoginProvider.GOOGLE
                this.providerId = "pid$uniqueValue"
                this.displayId = "did$uniqueValue"
                this.name = "testUser$uniqueValue"
                this.profileImageUrl = null
                this.introduce = "hello"
                this.isActive = true
                this.lastLoginAt = Instant.now()
            }
            UserId(savedUser.id.value)
        }
}
