package com.turnin.domain.thought.infrastructure.repository

import com.turnin.common.db.DatabaseException
import com.turnin.common.db.schema.KeywordEntity
import com.turnin.common.db.schema.Keywords
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserEntity
import com.turnin.common.db.schema.UserKeywordEntity
import com.turnin.common.db.schema.Users
import com.turnin.common.model.Role
import com.turnin.common.model.SocialLoginProvider
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.util.db.TestDatabaseFactory
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.jupiter.api.assertThrows

class ThoughtRepositoryImplTest {
    private val repository = ThoughtRepositoryImpl()

    @Before
    fun setUp() {
        TestDatabaseFactory.init()
    }

    @After
    fun teardown() {
        TestDatabaseFactory.cleanUp()
    }

    @Test
    fun `생각 생성 시 입력한 값으로 생성된 생각을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")

        // when
        val result = repository.create(userKeywordId, authorId, ThoughtContent("생각 내용"))

        // then
        assertEquals(userKeywordId, result.userKeywordId)
        assertEquals(authorId, result.authorId)
        assertEquals("생각 내용", result.content.value)
    }

    @Test
    fun `생각 생성 시 숨김 처리되지 않은 상태로 저장된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")

        // when
        val result = repository.create(userKeywordId, authorId, ThoughtContent("생각 내용"))

        // then
        val savedRow = TestDatabaseFactory.dbQuery {
            Thoughts
                .selectAll()
                .where { Thoughts.id eq result.id.value }
                .single()
        }
        assertEquals("생각 내용", savedRow[Thoughts.content])
        assertNull(savedRow[Thoughts.hiddenAt])
    }

    @Test
    fun `같은 사용자가 같은 게시물에 생각을 다시 남기면 중복 데이터 예외가 발생한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("첫 번째 생각"))

        // when, then
        assertThrows<DatabaseException.DuplicatedDataException> {
            repository.create(userKeywordId, authorId, ThoughtContent("두 번째 생각"))
        }
    }

    @Test
    fun `같은 게시물에 서로 다른 사용자가 생각을 남기면 각각 저장된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 생각"))

        // then
        assertEquals(2, countThoughts())
    }

    @Test
    fun `같은 사용자가 서로 다른 게시물에 생각을 남기면 각각 저장된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val otherUserKeywordId = insertUserKeywordAndReturnId(ownerId, "other")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.create(otherUserKeywordId, authorId, ThoughtContent("생각"))

        // then
        assertEquals(2, countThoughts())
    }

    @Test
    fun `남긴 생각이 숨김 처리되었으면 숨김 생각 존재 확인 시 true를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.existsHidden(userKeywordId, authorId)

        // then
        assertTrue(result)
    }

    @Test
    fun `남긴 생각이 노출 중이면 숨김 생각 존재 확인 시 false를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        val result = repository.existsHidden(userKeywordId, authorId)

        // then
        assertFalse(result)
    }

    @Test
    fun `다른 사용자의 생각만 숨김 처리되었으면 숨김 생각 존재 확인 시 false를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("생각"))
        hideThought(userKeywordId, otherAuthorId)

        // when
        val result = repository.existsHidden(userKeywordId, authorId)

        // then
        assertFalse(result)
    }

    @Test
    fun `다른 게시물의 생각만 숨김 처리되었으면 숨김 생각 존재 확인 시 false를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val otherUserKeywordId = insertUserKeywordAndReturnId(ownerId, "other")
        repository.create(otherUserKeywordId, authorId, ThoughtContent("생각"))
        hideThought(otherUserKeywordId, authorId)

        // when
        val result = repository.existsHidden(userKeywordId, authorId)

        // then
        assertFalse(result)
    }

    @Test
    fun `사용자 관련 생각 전체 삭제 시 사용자가 다른 게시물에 남긴 생각이 삭제된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByUserId(authorId)

        // then
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `사용자 관련 생각 전체 삭제 시 사용자의 게시물에 달린 생각이 삭제된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByUserId(ownerId)

        // then
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `사용자 관련 생각 전체 삭제 시 관련 없는 생각은 유지된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val targetUserId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByUserId(targetUserId)

        // then
        assertEquals(1L, countThoughts())
    }

    @Test
    fun `게시물별 생각 전체 삭제 시 다른 게시물의 생각은 유지하고 해당 게시물의 생각만 삭제한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val targetUserKeywordId = insertUserKeywordAndReturnId(ownerId, "target")
        val otherUserKeywordId = insertUserKeywordAndReturnId(ownerId, "other")
        repository.create(targetUserKeywordId, authorId, ThoughtContent("생각"))
        val otherThought = repository.create(otherUserKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByUserKeywordId(targetUserKeywordId)

        // then
        val remainingIds = TestDatabaseFactory.dbQuery {
            Thoughts.selectAll().map { it[Thoughts.id].value }
        }
        assertEquals(listOf(otherThought.id.value), remainingIds)
    }

    private suspend fun hideThought(userKeywordId: UserKeywordId, authorId: UserId) = TestDatabaseFactory.dbQuery {
        Thoughts.update({
            (Thoughts.userKeywordId eq userKeywordId.value) and (Thoughts.authorId eq authorId.value)
        }) {
            it[hiddenAt] = OffsetDateTime.parse("2026-01-01T00:00:00Z")
        }
    }

    private suspend fun countThoughts(): Long = TestDatabaseFactory.dbQuery {
        Thoughts.selectAll().count()
    }

    private suspend fun insertUserAndReturnId(uniqueValue: String): UserId = TestDatabaseFactory.dbQuery {
        val savedUser = UserEntity.new {
            this.role = Role.USER
            this.provider = SocialLoginProvider.GOOGLE
            this.providerId = "pid$uniqueValue"
            this.displayId = "did$uniqueValue"
            this.name = "honggd"
            this.profileImageUrl = null
            this.introduce = "hello"
            this.isActive = true
            this.lastLoginAt = Instant.now()
        }

        UserId(savedUser.id.value)
    }

    private suspend fun insertUserKeywordAndReturnId(
        userId: UserId,
        keyword: String,
    ): UserKeywordId = TestDatabaseFactory.dbQuery {
        val savedKeyword = KeywordEntity.new {
            this.keyword = keyword
            this.embedding = "embedding"
            this.createdBy = EntityID(userId.value, Users)
        }
        val savedUserKeyword = UserKeywordEntity.new {
            this.userId = EntityID(userId.value, Users)
            this.keywordId = EntityID(savedKeyword.id.value, Keywords)
            this.description = "description"
        }

        UserKeywordId(savedUserKeyword.id.value)
    }
}
