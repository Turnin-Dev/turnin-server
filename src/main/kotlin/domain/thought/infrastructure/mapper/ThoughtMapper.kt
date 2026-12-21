package com.turnin.domain.thought.infrastructure.mapper

import com.turnin.common.db.schema.ThoughtEntity
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent

internal object ThoughtMapper {
    fun ThoughtEntity.toDomain(): Thought =
        Thought(
            id = ThoughtId(this.id.value),
            userKeywordId = UserKeywordId(this.userKeywordId.value),
            authorId = UserId(this.authorId.value),
            content = ThoughtContent(this.content),
            createdAt = this.createdAt.toEpochSecond(),
        )
}
