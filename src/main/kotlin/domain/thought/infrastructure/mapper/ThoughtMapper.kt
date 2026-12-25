package com.turnin.domain.thought.infrastructure.mapper

import com.turnin.common.db.schema.ThoughtEntity
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.model.UserName
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.MyThought
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtAuthor
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtDeleteTarget
import com.turnin.domain.thought.domain.model.ThoughtDetail
import org.jetbrains.exposed.sql.ResultRow

internal object ThoughtMapper {
    fun ThoughtEntity.toDomain(): Thought =
        Thought(
            id = ThoughtId(this.id.value),
            userKeywordId = UserKeywordId(this.userKeywordId.value),
            authorId = UserId(this.authorId.value),
            content = ThoughtContent(this.content),
            createdAt = this.createdAt.toEpochSecond(),
        )

    /**
     * `thought`와 작성자(`user`) 컬럼을 포함한 조회 결과를 [ThoughtDetail]로 변환한다.
     */
    fun ResultRow.toThoughtDetail(): ThoughtDetail =
        ThoughtDetail(
            thought = Thought(
                id = ThoughtId(this[Thoughts.id].value),
                userKeywordId = UserKeywordId(this[Thoughts.userKeywordId].value),
                authorId = UserId(this[Thoughts.authorId].value),
                content = ThoughtContent(this[Thoughts.content]),
                createdAt = this[Thoughts.createdAt].toEpochSecond(),
            ),
            author = ThoughtAuthor(
                userId = UserId(this[Users.id].value),
                userName = UserName(this[Users.name]),
                profileImageUrl = this[Users.profileImageUrl],
            ),
        )

    /**
     * `thought` 컬럼을 포함한 조회 결과를 [MyThought]로 변환한다. 숨김 처리된 경우 본문은 제외한다.
     */
    fun ResultRow.toMyThought(): MyThought {
        val isHidden = this[Thoughts.hiddenAt] != null
        return MyThought(
            id = ThoughtId(this[Thoughts.id].value),
            content = if (isHidden) null else ThoughtContent(this[Thoughts.content]),
            isHidden = isHidden,
            createdAt = this[Thoughts.createdAt].toEpochSecond(),
        )
    }

    /**
     * `thought`와 게시물 작성자(`user_keyword.user_id`) 컬럼을 포함한 조회 결과를 [ThoughtDeleteTarget]으로 변환한다.
     */
    fun ResultRow.toThoughtDeleteTarget(): ThoughtDeleteTarget =
        ThoughtDeleteTarget(
            id = ThoughtId(this[Thoughts.id].value),
            authorId = UserId(this[Thoughts.authorId].value),
            userKeywordOwnerId = UserId(this[UserKeywords.userId].value),
        )
}
