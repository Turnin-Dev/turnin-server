package com.turnin.domain.thought.domain.model

import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId

/**
 * 삭제할 생각과 삭제 권한 판단에 필요한 정보
 *
 * @property id 생각 ID
 * @property authorId 생각 작성자 ID
 * @property userKeywordOwnerId 생각이 달린 게시물(사용자 키워드)의 작성자 ID
 */
data class ThoughtDeleteTarget(
    val id: ThoughtId,
    val authorId: UserId,
    val userKeywordOwnerId: UserId,
) {
    /**
     * 생각 작성자 또는 게시물 작성자만 삭제할 수 있다. (차단 관계여도 차단 전에 달린 생각은 각자 삭제할 수 있다.)
     */
    fun canBeDeletedBy(userId: UserId): Boolean = userId == authorId || userId == userKeywordOwnerId
}
