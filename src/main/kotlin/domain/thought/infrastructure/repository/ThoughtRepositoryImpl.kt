package com.turnin.domain.thought.infrastructure.repository

import com.turnin.common.db.DatabaseUtils.isNotBlockedRelationship
import com.turnin.common.db.extension.filterActiveUser
import com.turnin.common.db.schema.ThoughtEntity
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.db.suspendTransaction
import com.turnin.common.db.updateWithTimestamp
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.common.util.TurninDateTime
import com.turnin.common.util.toOffsetDateTime
import com.turnin.domain.thought.domain.model.MyThought
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtDeleteTarget
import com.turnin.domain.thought.domain.model.ThoughtDetail
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.infrastructure.mapper.ThoughtMapper.toDomain
import com.turnin.domain.thought.infrastructure.mapper.ThoughtMapper.toMyThought
import com.turnin.domain.thought.infrastructure.mapper.ThoughtMapper.toThoughtDeleteTarget
import com.turnin.domain.thought.infrastructure.mapper.ThoughtMapper.toThoughtDetail
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inSubQuery
import org.jetbrains.exposed.sql.SqlExpressionBuilder.isNull
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.andWhere
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.innerJoin
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.vendors.ForUpdateOption

class ThoughtRepositoryImpl : ThoughtRepository {
    override suspend fun lockActiveTarget(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): Boolean = suspendTransaction {
        // FOR SHARE: 비활성화(UPDATE)와 삭제는 막고, 다른 작성 요청의 FOR SHARE와는 충돌하지 않는다.
        // 교착 상태를 피하기 위해 탈퇴와 같은 순서(게시물 → 사용자)로 잠근다.
        val isUserKeywordActive = UserKeywords
            .select(UserKeywords.id)
            .where { (UserKeywords.id eq userKeywordId.value) and (UserKeywords.isActive eq true) }
            .forUpdate(ForUpdateOption.PostgreSQL.ForShare)
            .any()

        isUserKeywordActive &&
            Users
                .select(Users.id)
                .where { (Users.id eq authorId.value) and (Users.isActive eq true) }
                .forUpdate(ForUpdateOption.PostgreSQL.ForShare)
                .any()
    }

    override suspend fun create(
        userKeywordId: UserKeywordId,
        authorId: UserId,
        content: ThoughtContent,
    ): Thought = suspendTransaction {
        val savedThoughtEntity = ThoughtEntity.new {
            this.userKeywordId = EntityID(userKeywordId.value, UserKeywords)
            this.authorId = EntityID(authorId.value, Users)
            this.content = content.value
        }

        savedThoughtEntity.toDomain()
    }

    override suspend fun findVisibleDetails(
        currentUserId: UserId,
        userKeywordId: UserKeywordId,
        cursor: ThoughtId?,
        size: Int,
        excludeBlockedAuthors: Boolean,
    ): List<ThoughtDetail> = suspendTransaction {
        // idx_thought_user_keyword_id (user_keyword_id, id)로 최신순 조회한다.
        Thoughts
            .innerJoin(
                otherTable = Users,
                onColumn = { Thoughts.authorId },
                otherColumn = { Users.id },
            ).select(
                Thoughts.id,
                Thoughts.userKeywordId,
                Thoughts.authorId,
                Thoughts.content,
                Thoughts.createdAt,
                Users.id,
                Users.name,
                Users.profileImageUrl,
            ).where {
                (Thoughts.userKeywordId eq userKeywordId.value) and
                    Thoughts.hiddenAt.isNull() and
                    (Thoughts.authorId neq currentUserId.value)
            }.filterActiveUser()
            .apply {
                if (excludeBlockedAuthors) {
                    andWhere { isNotBlockedRelationship(myUserId = currentUserId.value, Thoughts.authorId) }
                }
            }.apply { cursor?.let { andWhere { Thoughts.id less it.value } } }
            .orderBy(Thoughts.id to SortOrder.DESC)
            .limit(size)
            .map { it.toThoughtDetail() }
    }

    override suspend fun findMine(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): MyThought? = suspendTransaction {
        // uq_thought_user_keyword_author (user_keyword_id, author_id)로 조회한다.
        Thoughts
            .select(Thoughts.id, Thoughts.content, Thoughts.hiddenAt, Thoughts.createdAt)
            .where { (Thoughts.userKeywordId eq userKeywordId.value) and (Thoughts.authorId eq authorId.value) }
            .singleOrNull()
            ?.toMyThought()
    }

    override suspend fun existsHidden(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): Boolean = suspendTransaction {
        Thoughts
            .select(Thoughts.id)
            .where {
                (Thoughts.userKeywordId eq userKeywordId.value) and
                    (Thoughts.authorId eq authorId.value) and
                    Thoughts.hiddenAt.isNotNull()
            }.limit(1)
            .any()
    }

    override suspend fun findDeleteTarget(thoughtId: ThoughtId): ThoughtDeleteTarget? = suspendTransaction {
        Thoughts
            .innerJoin(
                otherTable = UserKeywords,
                onColumn = { Thoughts.userKeywordId },
                otherColumn = { UserKeywords.id },
            ).select(Thoughts.id, Thoughts.authorId, UserKeywords.userId)
            .where { (Thoughts.id eq thoughtId.value) and Thoughts.hiddenAt.isNull() }
            .singleOrNull()
            ?.toThoughtDeleteTarget()
    }

    override suspend fun delete(thoughtId: ThoughtId): Boolean = suspendTransaction {
        Thoughts.deleteWhere { (id eq thoughtId.value) and hiddenAt.isNull() } > 0
    }

    override suspend fun findVisibleById(thoughtId: ThoughtId): Thought? = suspendTransaction {
        ThoughtEntity
            .find { (Thoughts.id eq thoughtId.value) and Thoughts.hiddenAt.isNull() }
            .singleOrNull()
            ?.toDomain()
    }

    override suspend fun hide(thoughtId: ThoughtId): Boolean = suspendTransaction {
        Thoughts.updateWithTimestamp({ (Thoughts.id eq thoughtId.value) and Thoughts.hiddenAt.isNull() }) {
            it[hiddenAt] = TurninDateTime.now().toOffsetDateTime()
        } > 0
    }

    override suspend fun deleteAllByUserId(userId: UserId): Unit = suspendTransaction {
        // 작성자 조건(author_id)은 인덱스가 없어 seq scan 된다. (Thoughts 주석 참고)
        val userKeywordIdsOfUser = UserKeywords
            .select(UserKeywords.id)
            .where { UserKeywords.userId eq userId.value }

        Thoughts.deleteWhere {
            (authorId eq userId.value) or (userKeywordId inSubQuery userKeywordIdsOfUser)
        }
    }

    override suspend fun deleteAllByUserKeywordId(userKeywordId: UserKeywordId): Unit = suspendTransaction {
        Thoughts.deleteWhere { Thoughts.userKeywordId eq userKeywordId.value }
    }
}
