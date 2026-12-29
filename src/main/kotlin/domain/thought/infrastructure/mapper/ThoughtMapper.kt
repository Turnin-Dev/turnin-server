package com.turnin.domain.thought.infrastructure.mapper

import com.turnin.common.db.schema.Keywords
import com.turnin.common.db.schema.Thoughts
import com.turnin.common.db.schema.UserKeywords
import com.turnin.common.db.schema.Users
import com.turnin.common.model.KeywordName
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
import com.turnin.domain.thought.domain.model.WrittenThought
import com.turnin.domain.thought.domain.model.WrittenThoughtTarget
import org.jetbrains.exposed.sql.ResultRow

internal object ThoughtMapper {
    /**
     * `thought`와 게시물(`user_keyword`)을 JOIN한 조회 결과를 [Thought]로 변환한다.
     */
    fun ResultRow.toThought(): Thought =
        Thought(
            id = ThoughtId(this[Thoughts.id].value),
            userKeywordId = UserKeywordId(this[UserKeywords.id].value),
            authorId = UserId(this[Thoughts.authorId].value),
            content = ThoughtContent(this[Thoughts.content]),
            createdAt = this[Thoughts.createdAt].toEpochSecond(),
        )

    /**
     * `thought`와 작성자(`user`) 컬럼을 포함한 조회 결과를 [ThoughtDetail]로 변환한다.
     *
     * @param userKeywordId 조회 조건으로 사용한 게시물 ID (`thought.user_keyword_id`는 게시물이 파기되면 `null`이 되므로 조회 조건 값을 사용)
     */
    fun ResultRow.toThoughtDetail(userKeywordId: UserKeywordId): ThoughtDetail =
        ThoughtDetail(
            thought = Thought(
                id = ThoughtId(this[Thoughts.id].value),
                userKeywordId = userKeywordId,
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
     * `thought`, 키워드, 게시물(`user_keyword`)과 게시물 작성자(`user`)를 LEFT JOIN한 조회 결과를 [WrittenThought]로 변환한다.
     *
     * 게시물 또는 게시물 작성자가 JOIN 되지 않았으면(볼 수 없는 게시물) 게시물 정보는 `null`이다. 숨김 처리된 경우 본문은 제외한다.
     */
    fun ResultRow.toWrittenThought(): WrittenThought {
        val isHidden = this[Thoughts.hiddenAt] != null
        val userKeywordId = this.getOrNull(UserKeywords.id)
        val ownerId = this.getOrNull(Users.id)
        val target = if (userKeywordId != null && ownerId != null) {
            WrittenThoughtTarget(
                userKeywordId = UserKeywordId(userKeywordId.value),
                owner = ThoughtAuthor(
                    userId = UserId(ownerId.value),
                    userName = UserName(this[Users.name]),
                    profileImageUrl = this[Users.profileImageUrl],
                ),
            )
        } else {
            null
        }
        return WrittenThought(
            id = ThoughtId(this[Thoughts.id].value),
            keywordName = KeywordName(this[Keywords.keyword]),
            content = if (isHidden) null else ThoughtContent(this[Thoughts.content]),
            isHidden = isHidden,
            createdAt = this[Thoughts.createdAt].toEpochSecond(),
            target = target,
        )
    }

    /**
     * `thought`와 게시물 작성자(`user_keyword.user_id`) 컬럼을 포함한 조회 결과를 [ThoughtDeleteTarget]으로 변환한다.
     */
    fun ResultRow.toThoughtDeleteTarget(): ThoughtDeleteTarget =
        ThoughtDeleteTarget(
            id = ThoughtId(this[Thoughts.id].value),
            authorId = UserId(this[Thoughts.authorId].value),
            userKeywordOwnerId = this.getOrNull(UserKeywords.userId)?.let { UserId(it.value) },
        )
}
