package com.turnin.domain.thought.infrastructure.repository

import com.turnin.common.db.schema.ThoughtEntity
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.db.suspendTransaction
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.infrastructure.mapper.ThoughtMapper.toDomain
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.and

class ThoughtRepositoryImpl : ThoughtRepository {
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
}
