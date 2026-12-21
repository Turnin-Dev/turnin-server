package com.turnin.domain.userKeyword.infrastructure.repository.impl

import com.turnin.common.db.DatabaseUtils.isNotBlockedRelationship
import com.turnin.common.db.extension.filterActiveUser
import com.turnin.common.db.extension.filterActiveUserKeyword
import com.turnin.common.db.schema.Keywords
import com.turnin.common.db.schema.Reports
import com.turnin.common.db.schema.UserKeywordEntity
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.db.suspendTransaction
import com.turnin.common.db.updateWithTimestamp
import com.turnin.common.model.id.KeywordId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.common.util.TurninDateTime
import com.turnin.domain.userKeyword.domain.model.Description
import com.turnin.domain.userKeyword.domain.model.UserKeyword
import com.turnin.domain.userKeyword.domain.model.UserKeywordDetail
import com.turnin.domain.userKeyword.domain.model.UserKeywordPatch
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.domain.userKeyword.infrastructure.mapper.UserKeywordMapper.toDetail
import com.turnin.domain.userKeyword.infrastructure.mapper.UserKeywordMapper.toDomain
import java.time.Instant
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.andWhere
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.innerJoin
import org.jetbrains.exposed.sql.notExists
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update

class UserKeywordRepositoryImpl : UserKeywordRepository {
    override suspend fun findById(userKeywordId: UserKeywordId): UserKeyword? = suspendTransaction {
        UserKeywords
            .selectAll()
            .where { UserKeywords.id eq userKeywordId.value }
            .filterActiveUserKeyword()
            .map { it.toDomain() }
            .singleOrNull()
    }

    override suspend fun findListByUserId(userId: UserId): List<UserKeyword> = suspendTransaction {
        UserKeywords
            .select(
                UserKeywords.id,
                UserKeywords.userId,
                UserKeywords.keywordId,
                UserKeywords.description,
                UserKeywords.createdAt,
                UserKeywords.updatedAt,
            ).where(UserKeywords.userId eq userId.value)
            .filterActiveUserKeyword()
            .map { row -> row.toDomain() }
    }

    override suspend fun findByKeywordIdAndUserId(
        keywordId: KeywordId,
        userId: UserId,
    ): UserKeyword? = suspendTransaction {
        UserKeywords
            .select(
                UserKeywords.id,
                UserKeywords.userId,
                UserKeywords.keywordId,
                UserKeywords.description,
                UserKeywords.createdAt,
                UserKeywords.updatedAt,
            ).where(
                (UserKeywords.keywordId eq keywordId.value) and
                    (UserKeywords.userId eq userId.value),
            ).filterActiveUserKeyword()
            .map { it.toDomain() }
            .singleOrNull()
    }

    override suspend fun getDetailById(
        currentUserId: UserId,
        userKeywordId: UserKeywordId,
    ): UserKeywordDetail? = suspendTransaction {
        val joinQuery = UserKeywords
            .innerJoin(
                otherTable = Keywords,
                onColumn = { UserKeywords.keywordId },
                otherColumn = { Keywords.id },
            ).innerJoin(
                otherTable = Users,
                onColumn = { UserKeywords.userId },
                otherColumn = { Users.id },
            )

        joinQuery
            .select(
                UserKeywords.id,
                UserKeywords.keywordId,
                UserKeywords.description,
                UserKeywords.thoughtEnabled,
                UserKeywords.createdAt,
                UserKeywords.updatedAt,
                Keywords.keyword,
                Users.id,
                Users.name,
                Users.profileImageUrl,
            ).where {
                (UserKeywords.id eq userKeywordId.value) and
                    isNotBlockedRelationship(myUserId = currentUserId.value, Users.id)
            }.filterActiveUser()
            .filterActiveUserKeyword()
            .map { it.toDetail() }
            .singleOrNull()
    }

    override suspend fun getDetailsByUserId(
        currentUserId: UserId,
        userId: UserId,
    ): List<UserKeywordDetail> = suspendTransaction {
        val joinQuery = UserKeywords
            .innerJoin(
                otherTable = Keywords,
                onColumn = { UserKeywords.keywordId },
                otherColumn = { Keywords.id },
            ).innerJoin(
                otherTable = Users,
                onColumn = { UserKeywords.userId },
                otherColumn = { Users.id },
            )

        joinQuery
            .select(
                UserKeywords.id,
                UserKeywords.keywordId,
                UserKeywords.description,
                UserKeywords.thoughtEnabled,
                UserKeywords.createdAt,
                UserKeywords.updatedAt,
                Keywords.keyword,
                Users.id,
                Users.name,
                Users.profileImageUrl,
            ).where {
                (UserKeywords.userId eq userId.value) and
                    isNotBlockedRelationship(myUserId = currentUserId.value, Users.id)
            }.filterActiveUser()
            .filterActiveUserKeyword()
            .map { it.toDetail() }
    }

    override suspend fun findDescriptionById(
        ownerId: UserId,
        userKeywordId: UserKeywordId,
    ): Description? = suspendTransaction {
        UserKeywords
            .select(UserKeywords.description)
            .where((UserKeywords.id eq userKeywordId.value) and (UserKeywords.userId eq ownerId.value))
            .filterActiveUserKeyword()
            .map {
                it[UserKeywords.description]?.let {
                    Description(it)
                }
            }.singleOrNull()
    }

    override suspend fun countByUserId(userId: UserId): Long = suspendTransaction {
        UserKeywords
            .selectAll()
            .where { UserKeywords.userId eq userId.value }
            .filterActiveUserKeyword()
            .count()
    }

    override suspend fun create(
        keywordId: KeywordId,
        userId: UserId,
        description: Description,
        thoughtEnabled: Boolean,
    ): UserKeyword = suspendTransaction {
        val savedUserKeywordEntity = UserKeywordEntity.new {
            this.keywordId = EntityID(keywordId.value, Keywords)
            this.userId = EntityID(userId.value, Users)
            this.description = description.value
            this.thoughtEnabled = thoughtEnabled
        }

        savedUserKeywordEntity.toDomain()
    }

    override suspend fun update(
        ownerId: UserId,
        patch: UserKeywordPatch,
    ): Boolean = suspendTransaction {
        UserKeywords.updateWithTimestamp({
            (UserKeywords.id eq patch.userKeywordId.value) and
                (UserKeywords.userId eq ownerId.value) and
                (UserKeywords.isActive eq true)
        }) {
            it[description] = patch.description.value
        } > 0
    }

    override suspend fun updateThoughtEnabled(
        ownerId: UserId,
        userKeywordId: UserKeywordId,
        thoughtEnabled: Boolean,
    ): Boolean = suspendTransaction {
        // updated_at은 탐색의 최근 활동 순 정렬에 쓰이므로, 설정 변경으로는 갱신하지 않는다.
        UserKeywords.update({
            (UserKeywords.id eq userKeywordId.value) and
                (UserKeywords.userId eq ownerId.value) and
                (UserKeywords.isActive eq true)
        }) {
            it[UserKeywords.thoughtEnabled] = thoughtEnabled
        } > 0
    }

    override suspend fun delete(
        ownerId: UserId,
        userKeywordId: UserKeywordId,
    ): Boolean = suspendTransaction {
        UserKeywords.deleteWhere {
            (UserKeywords.id eq userKeywordId.value) and (UserKeywords.userId eq ownerId.value)
        } > 0
    }

    override suspend fun deleteByUserId(userId: UserId): Unit = suspendTransaction {
        UserKeywords.deleteWhere { UserKeywords.userId eq userId.value }
    }

    override suspend fun deleteUnreportedByUserId(userId: UserId): Unit = suspendTransaction {
        val reportOfUserKeyword = Reports
            .select(Reports.id)
            .where { Reports.reportedUserKeywordId eq UserKeywords.id }

        UserKeywords.deleteWhere {
            (UserKeywords.userId eq userId.value) and notExists(reportOfUserKeyword)
        }
    }

    override suspend fun deactivate(
        ownerId: UserId,
        userKeywordId: UserKeywordId,
    ): Boolean = suspendTransaction {
        UserKeywords.updateWithTimestamp({
            (UserKeywords.id eq userKeywordId.value) and (UserKeywords.userId eq ownerId.value)
        }) {
            it[isActive] = false
        }
    } > 0

    override suspend fun softDelete(
        ownerId: UserId,
        userKeywordId: UserKeywordId,
    ): Boolean = suspendTransaction {
        UserKeywords.updateWithTimestamp({
            (UserKeywords.id eq userKeywordId.value) and (UserKeywords.userId eq ownerId.value)
        }) {
            it[isActive] = false
            it[deletedAt] = TurninDateTime.now()
        }
    } > 0

    override suspend fun softDeleteAll(userId: UserId): Unit = suspendTransaction {
        // 이미 삭제된 키워드는 기존 삭제 시각을 유지한다. (삭제된 키워드는 이미 비활성화 상태)
        UserKeywords.updateWithTimestamp({
            (UserKeywords.userId eq userId.value) and UserKeywords.deletedAt.isNull()
        }) {
            it[isActive] = false
            it[deletedAt] = TurninDateTime.now()
        }
    }

    override suspend fun findIdsDeletedBefore(
        deletedBefore: Instant,
        limit: Int,
        afterId: Long?,
    ): List<Long> = suspendTransaction {
        UserKeywords
            .select(UserKeywords.id)
            .where { UserKeywords.deletedAt lessEq deletedBefore }
            .apply { afterId?.let { andWhere { UserKeywords.id greater it } } }
            .orderBy(UserKeywords.id)
            .limit(limit)
            .map { it[UserKeywords.id].value }
    }

    override suspend fun deleteByIds(userKeywordIds: List<Long>): Unit = suspendTransaction {
        UserKeywords.deleteWhere { UserKeywords.id inList userKeywordIds }
    }
}
