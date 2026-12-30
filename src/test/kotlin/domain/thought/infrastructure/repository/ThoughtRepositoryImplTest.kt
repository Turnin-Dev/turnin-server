package com.turnin.domain.thought.infrastructure.repository

import com.turnin.common.db.DatabaseException
import com.turnin.common.db.schema.BlockReasons
import com.turnin.common.db.schema.Blocks
import com.turnin.common.db.schema.KeywordEntity
import com.turnin.common.db.schema.Keywords
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserEntity
import com.turnin.common.db.schema.UserKeywordEntity
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.model.Role
import com.turnin.common.model.SocialLoginProvider
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtDeleteTarget
import com.turnin.util.db.TestDatabaseFactory
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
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
    fun `생각 생성 시 게시물의 키워드 ID를 함께 저장한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val keywordId = findKeywordIdOfUserKeyword(userKeywordId)

        // when
        val result = repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // then
        assertEquals(keywordId, findKeywordIdOfThought(result.id))
    }

    @Test
    fun `작성자의 생각 전체 삭제 시 작성자가 남긴 생각이 삭제된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByAuthorId(authorId)

        // then
        assertEquals(0L, countThoughts())
    }

    @Test
    fun `작성자의 생각 전체 삭제 시 작성자의 게시물에 다른 사용자가 남긴 생각은 유지된다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        repository.deleteAllByAuthorId(ownerId)

        // then
        assertEquals(listOf(thought.id.value), findAllThoughtIds())
    }

    @Test
    fun `게시물이 파기되면 생각은 유지되고 게시물 연결만 끊긴다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        TestDatabaseFactory.dbQuery { UserKeywords.deleteWhere { id eq userKeywordId.value } }

        // then
        val savedRow = TestDatabaseFactory.dbQuery {
            Thoughts.selectAll().where { Thoughts.id eq thought.id.value }.single()
        }
        assertNull(savedRow[Thoughts.userKeywordId])
    }

    @Test
    fun `생각 목록 조회 시 게시물의 생각을 최신순으로 작성자 정보와 함께 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3", name = "작성자", profileImageUrl = "https://image.com/a.jpg")
        val otherAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val older = repository.create(userKeywordId, authorId, ThoughtContent("먼저 쓴 생각"))
        val newer = repository.create(userKeywordId, otherAuthorId, ThoughtContent("나중에 쓴 생각"))

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(newer.id, older.id), result.map { it.thought.id })
        val olderDetail = result.last()
        assertEquals("먼저 쓴 생각", olderDetail.thought.content.value)
        assertEquals(authorId, olderDetail.author.userId)
        assertEquals("작성자", olderDetail.author.userName.value)
        assertEquals("https://image.com/a.jpg", olderDetail.author.profileImageUrl)
    }

    @Test
    fun `생각 목록 조회 시 다른 게시물의 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val otherUserKeywordId = insertUserKeywordAndReturnId(ownerId, "other")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(otherUserKeywordId, authorId, ThoughtContent("다른 게시물의 생각"))

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `생각 목록 조회 시 숨김 처리된 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val hiddenAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, hiddenAuthorId, ThoughtContent("숨겨질 생각"))
        hideThought(userKeywordId, hiddenAuthorId)

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `생각 목록 조회 시 조회자 본인의 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, viewerId, ThoughtContent("내 생각"))

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `생각 목록 조회 시 비활성화된 작성자의 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val inactiveAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, inactiveAuthorId, ThoughtContent("비활성 작성자의 생각"))
        deactivateUser(inactiveAuthorId)

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `차단 관계 제외 옵션을 켜면 조회자가 차단한 사용자의 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val blockedAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, blockedAuthorId, ThoughtContent("차단된 작성자의 생각"))
        insertBlock(blockerId = viewerId, blockedId = blockedAuthorId)

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `차단 관계 제외 옵션을 켜면 조회자를 차단한 사용자의 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val authorId = insertUserAndReturnId("3")
        val blockingAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, blockingAuthorId, ThoughtContent("나를 차단한 작성자의 생각"))
        insertBlock(blockerId = blockingAuthorId, blockedId = viewerId)

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `차단 관계 제외 옵션을 끄면 차단 관계인 사용자의 생각도 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val blockedAuthorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, blockedAuthorId, ThoughtContent("차단 전에 달린 생각"))
        insertBlock(blockerId = ownerId, blockedId = blockedAuthorId)

        // when
        val result = repository.findVisibleDetails(ownerId, userKeywordId, null, 10, excludeBlockedAuthors = false)

        // then
        assertEquals(listOf(thought.id), result.map { it.thought.id })
    }

    @Test
    fun `커서를 지정하면 커서보다 먼저 작성된 생각만 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val firstAuthorId = insertUserAndReturnId("3")
        val secondAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val first = repository.create(userKeywordId, firstAuthorId, ThoughtContent("첫 번째"))
        val second = repository.create(userKeywordId, secondAuthorId, ThoughtContent("두 번째"))

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, second.id, 10, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(first.id), result.map { it.thought.id })
    }

    @Test
    fun `조회 개수를 지정하면 최신 생각부터 그 개수만큼만 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val viewerId = insertUserAndReturnId("2")
        val firstAuthorId = insertUserAndReturnId("3")
        val secondAuthorId = insertUserAndReturnId("4")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, firstAuthorId, ThoughtContent("첫 번째"))
        val second = repository.create(userKeywordId, secondAuthorId, ThoughtContent("두 번째"))

        // when
        val result = repository.findVisibleDetails(viewerId, userKeywordId, null, 1, excludeBlockedAuthors = true)

        // then
        assertEquals(listOf(second.id), result.map { it.thought.id })
    }

    @Test
    fun `내 생각 조회 시 남긴 생각을 본문과 함께 숨김 아님으로 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("내 생각"))

        // when
        val result = repository.findMine(userKeywordId, authorId)

        // then
        assertEquals(thought.id, result?.id)
        assertEquals("내 생각", result?.content?.value)
        assertEquals(false, result?.isHidden)
    }

    @Test
    fun `내 생각 조회 시 숨김 처리된 생각은 본문 없이 숨김으로 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("내 생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.findMine(userKeywordId, authorId)

        // then
        assertEquals(thought.id, result?.id)
        assertNull(result?.content)
        assertEquals(true, result?.isHidden)
    }

    @Test
    fun `내 생각 조회 시 이 게시물에 남긴 생각이 없으면 null을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val otherUserKeywordId = insertUserKeywordAndReturnId(ownerId, "other")
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 사용자의 생각"))
        repository.create(otherUserKeywordId, authorId, ThoughtContent("다른 게시물에 남긴 생각"))

        // when
        val result = repository.findMine(userKeywordId, authorId)

        // then
        assertNull(result)
    }

    @Test
    fun `삭제 대상 조회 시 생각 작성자와 게시물 작성자를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))

        // when
        val result = repository.findDeleteTarget(thought.id)

        // then
        assertEquals(ThoughtDeleteTarget(thought.id, authorId, ownerId), result)
    }

    @Test
    fun `삭제 대상 조회 시 숨김 처리된 생각이면 null을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.findDeleteTarget(thought.id)

        // then
        assertNull(result)
    }

    @Test
    fun `삭제 대상 조회 시 게시물을 볼 수 없으면 게시물 작성자 없이 생각 작성자를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        deactivateUserKeyword(userKeywordId)

        // when
        val result = repository.findDeleteTarget(thought.id)

        // then
        assertEquals(ThoughtDeleteTarget(thought.id, authorId, userKeywordOwnerId = null), result)
    }

    @Test
    fun `삭제 대상 조회 시 게시물이 파기되었으면 게시물 작성자 없이 생각 작성자를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        TestDatabaseFactory.dbQuery { UserKeywords.deleteWhere { id eq userKeywordId.value } }

        // when
        val result = repository.findDeleteTarget(thought.id)

        // then
        assertEquals(ThoughtDeleteTarget(thought.id, authorId, userKeywordOwnerId = null), result)
    }

    @Test
    fun `삭제 대상 조회 시 생각이 없으면 null을 반환한다`() = runTest {
        // when
        val result = repository.findDeleteTarget(ThoughtId(999L))

        // then
        assertNull(result)
    }

    @Test
    fun `생각 삭제 시 지정한 생각만 삭제하고 true를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        val otherThought = repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 생각"))

        // when
        val result = repository.delete(thought.id)

        // then
        assertTrue(result)
        assertEquals(listOf(otherThought.id.value), findAllThoughtIds())
    }

    @Test
    fun `생각 삭제 시 숨김 처리된 생각은 삭제하지 않고 false를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.delete(thought.id)

        // then
        assertFalse(result)
        assertEquals(listOf(thought.id.value), findAllThoughtIds())
    }

    @Test
    fun `신고 대상 조회 시 지정한 생각을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 생각"))

        // when
        val result = repository.findReportTarget(thought.id)

        // then
        assertEquals(thought, result)
    }

    @Test
    fun `신고 대상 조회 시 숨김 처리된 생각이면 null을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.findReportTarget(thought.id)

        // then
        assertNull(result)
    }

    @Test
    fun `신고 대상 조회 시 게시물을 볼 수 없으면 null을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        deactivateUserKeyword(userKeywordId)

        // when
        val result = repository.findReportTarget(thought.id)

        // then
        assertNull(result)
    }

    @Test
    fun `신고 대상 조회 시 생각이 없으면 null을 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val otherAuthorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 생각"))

        // when
        val result = repository.findReportTarget(ThoughtId(999L))

        // then
        assertNull(result)
    }

    @Test
    fun `생각 숨김 처리 시 지정한 생각만 숨김 시각을 기록하고 true를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        val otherThought = repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 생각"))

        // when
        val result = repository.hide(thought.id)

        // then
        assertTrue(result)
        assertNotNull(findHiddenAt(thought.id))
        assertNull(findHiddenAt(otherThought.id))
    }

    @Test
    fun `이미 숨김 처리된 생각을 숨김 처리하면 숨김 시각을 바꾸지 않고 false를 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        val hiddenAt = Instant.parse("2026-01-01T00:00:00Z")
        hideThought(userKeywordId, authorId, hiddenAt)

        // when
        val result = repository.hide(thought.id)

        // then
        assertFalse(result)
        assertEquals(hiddenAt, findHiddenAt(thought.id))
    }

    @Test
    fun `내가 남긴 생각 조회 시 최신순으로 키워드와 게시물 정보를 함께 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1", name = "작성자", profileImageUrl = "https://image.com/a.jpg")
        val authorId = insertUserAndReturnId("2")
        val firstUserKeywordId = insertUserKeywordAndReturnId(ownerId, "용기")
        val secondUserKeywordId = insertUserKeywordAndReturnId(ownerId, "바다")
        val older = repository.create(firstUserKeywordId, authorId, ThoughtContent("먼저 쓴 생각"))
        val newer = repository.create(secondUserKeywordId, authorId, ThoughtContent("나중에 쓴 생각"))

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        assertEquals(listOf(newer.id, older.id), result.map { it.id })
        val olderThought = result.last()
        assertEquals("용기", olderThought.keywordName.value)
        assertEquals("먼저 쓴 생각", olderThought.content?.value)
        assertFalse(olderThought.isHidden)
        val target = assertNotNull(olderThought.target)
        assertEquals(firstUserKeywordId, target.userKeywordId)
        assertEquals(ownerId, target.owner.userId)
        assertEquals("작성자", target.owner.userName.value)
        assertEquals("https://image.com/a.jpg", target.owner.profileImageUrl)
    }

    @Test
    fun `내가 남긴 생각 조회 시 다른 사용자가 남긴 생각은 제외한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val otherAuthorId = insertUserAndReturnId("3")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("내 생각"))
        repository.create(userKeywordId, otherAuthorId, ThoughtContent("다른 사람 생각"))

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        assertEquals(listOf(thought.id), result.map { it.id })
    }

    @Test
    fun `내가 남긴 생각 조회 시 숨김 처리된 생각은 본문 없이 숨김으로 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        hideThought(userKeywordId, authorId)

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val hiddenThought = result.single()
        assertEquals(thought.id, hiddenThought.id)
        assertNull(hiddenThought.content)
        assertTrue(hiddenThought.isHidden)
    }

    @Test
    fun `내가 남긴 생각 조회 시 게시물이 비활성화되었으면 게시물 정보 없이 키워드와 함께 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "용기")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        deactivateUserKeyword(userKeywordId)

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val writtenThought = result.single()
        assertEquals(thought.id, writtenThought.id)
        assertEquals("용기", writtenThought.keywordName.value)
        assertEquals("생각", writtenThought.content?.value)
        assertNull(writtenThought.target)
    }

    @Test
    fun `내가 남긴 생각 조회 시 게시물이 파기되었으면 게시물 정보 없이 키워드와 함께 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "용기")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        TestDatabaseFactory.dbQuery { UserKeywords.deleteWhere { id eq userKeywordId.value } }

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val writtenThought = result.single()
        assertEquals(thought.id, writtenThought.id)
        assertEquals("용기", writtenThought.keywordName.value)
        assertNull(writtenThought.target)
    }

    @Test
    fun `내가 남긴 생각 조회 시 게시물 작성자가 비활성화되었으면 게시물 정보 없이 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        deactivateUser(ownerId)

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val writtenThought = result.single()
        assertEquals(thought.id, writtenThought.id)
        assertNull(writtenThought.target)
    }

    @Test
    fun `내가 남긴 생각 조회 시 내가 게시물 작성자를 차단했으면 게시물 정보 없이 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        insertBlock(blockerId = authorId, blockedId = ownerId)

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val writtenThought = result.single()
        assertEquals(thought.id, writtenThought.id)
        assertNull(writtenThought.target)
    }

    @Test
    fun `내가 남긴 생각 조회 시 게시물 작성자가 나를 차단했으면 게시물 정보 없이 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val userKeywordId = insertUserKeywordAndReturnId(ownerId, "keyword")
        val thought = repository.create(userKeywordId, authorId, ThoughtContent("생각"))
        insertBlock(blockerId = ownerId, blockedId = authorId)

        // when
        val result = repository.findWritten(authorId, null, 10)

        // then
        val writtenThought = result.single()
        assertEquals(thought.id, writtenThought.id)
        assertNull(writtenThought.target)
    }

    @Test
    fun `내가 남긴 생각 조회 시 커서를 지정하면 커서보다 먼저 작성된 생각만 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val firstUserKeywordId = insertUserKeywordAndReturnId(ownerId, "first")
        val secondUserKeywordId = insertUserKeywordAndReturnId(ownerId, "second")
        val first = repository.create(firstUserKeywordId, authorId, ThoughtContent("첫 번째"))
        val second = repository.create(secondUserKeywordId, authorId, ThoughtContent("두 번째"))

        // when
        val result = repository.findWritten(authorId, second.id, 10)

        // then
        assertEquals(listOf(first.id), result.map { it.id })
    }

    @Test
    fun `내가 남긴 생각 조회 시 조회 개수를 지정하면 최신 생각부터 그 개수만큼만 반환한다`() = runTest {
        // given
        val ownerId = insertUserAndReturnId("1")
        val authorId = insertUserAndReturnId("2")
        val firstUserKeywordId = insertUserKeywordAndReturnId(ownerId, "first")
        val secondUserKeywordId = insertUserKeywordAndReturnId(ownerId, "second")
        repository.create(firstUserKeywordId, authorId, ThoughtContent("첫 번째"))
        val second = repository.create(secondUserKeywordId, authorId, ThoughtContent("두 번째"))

        // when
        val result = repository.findWritten(authorId, null, 1)

        // then
        assertEquals(listOf(second.id), result.map { it.id })
    }

    private suspend fun deactivateUser(userId: UserId) = TestDatabaseFactory.dbQuery {
        Users.update({ Users.id eq userId.value }) { it[isActive] = false }
    }

    private suspend fun insertBlock(blockerId: UserId, blockedId: UserId) = TestDatabaseFactory.dbQuery {
        Blocks.insert {
            it[Blocks.blockerId] = EntityID(blockerId.value, Users)
            it[Blocks.blockedId] = EntityID(blockedId.value, Users)
            it[Blocks.reasonId] = EntityID(1L, BlockReasons) // 기존 initData에서 생성된 차단 사유
        }
    }

    private suspend fun hideThought(
        userKeywordId: UserKeywordId,
        authorId: UserId,
        hiddenAt: Instant = Instant.parse("2026-01-01T00:00:00Z"),
    ) = TestDatabaseFactory.dbQuery {
        Thoughts.update({
            (Thoughts.userKeywordId eq userKeywordId.value) and (Thoughts.authorId eq authorId.value)
        }) {
            it[Thoughts.hiddenAt] = hiddenAt.atOffset(ZoneOffset.UTC)
        }
    }

    private suspend fun findHiddenAt(thoughtId: ThoughtId): Instant? = TestDatabaseFactory.dbQuery {
        Thoughts.selectAll().where { Thoughts.id eq thoughtId.value }.single()[Thoughts.hiddenAt]?.toInstant()
    }

    private suspend fun deactivateUserKeyword(userKeywordId: UserKeywordId) = TestDatabaseFactory.dbQuery {
        UserKeywords.update({ UserKeywords.id eq userKeywordId.value }) { it[isActive] = false }
    }

    private suspend fun findKeywordIdOfUserKeyword(userKeywordId: UserKeywordId): Long = TestDatabaseFactory.dbQuery {
        UserKeywords.selectAll().where { UserKeywords.id eq userKeywordId.value }.single()[UserKeywords.keywordId].value
    }

    private suspend fun findKeywordIdOfThought(thoughtId: ThoughtId): Long = TestDatabaseFactory.dbQuery {
        Thoughts.selectAll().where { Thoughts.id eq thoughtId.value }.single()[Thoughts.keywordId].value
    }

    private suspend fun findAllThoughtIds(): List<Long> = TestDatabaseFactory.dbQuery {
        Thoughts.selectAll().map { it[Thoughts.id].value }
    }

    private suspend fun countThoughts(): Long = TestDatabaseFactory.dbQuery {
        Thoughts.selectAll().count()
    }

    private suspend fun insertUserAndReturnId(
        uniqueValue: String,
        name: String = "honggd",
        profileImageUrl: String? = null,
    ): UserId = TestDatabaseFactory.dbQuery {
        val savedUser = UserEntity.new {
            this.role = Role.USER
            this.provider = SocialLoginProvider.GOOGLE
            this.providerId = "pid$uniqueValue"
            this.displayId = "did$uniqueValue"
            this.name = name
            this.profileImageUrl = profileImageUrl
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
