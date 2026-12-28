package com.turnin.domain.thought.domain.model

import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId

/**
 * 삭제할 생각과 삭제 권한 판단에 필요한 정보
 *
 * @property id 생각 ID
 * @property authorId 생각 작성자 ID
 * @property userKeywordOwnerId 생각이 달린 게시물(사용자 키워드)의 작성자 ID. 게시물이 삭제되었거나 숨김 처리되었다면 `null`
 */
data class ThoughtDeleteTarget(
    val id: ThoughtId,
    val authorId: UserId,
    val userKeywordOwnerId: UserId?,
) {
    /**
     * 생각 작성자 또는 게시물 작성자만 삭제할 수 있다. (차단 관계여도 차단 전에 달린 생각은 각자 삭제할 수 있다.)
     *
     * 게시물이 삭제되었거나 숨김 처리된 경우에는 생각 작성자만 삭제할 수 있다. (생각은 생각 작성자의 글로 보존)
     */
    fun canBeDeletedBy(userId: UserId): Boolean = userId == authorId || userId == userKeywordOwnerId
}
