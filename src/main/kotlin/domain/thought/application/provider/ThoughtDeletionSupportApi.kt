package com.turnin.domain.thought.application.provider

import com.turnin.common.model.id.UserId
import com.turnin.domain.thought.domain.repository.ThoughtRepository

/**
 * 외부에 제공할 Thought 삭제 제공 API
 */
class ThoughtDeletionSupportApi(private val thoughtRepository: ThoughtRepository) {
    /**
     * 사용자가 남긴 생각을 전부 삭제한다. (계정 삭제)
     *
     * 사용자의 게시물에 다른 사용자가 남긴 생각은 생각 작성자의 글이므로 삭제하지 않는다. (게시물이 파기되면 연결만 끊긴다)
     *
     * @param userId 사용자 ID
     */
    suspend fun deleteAllByAuthorId(userId: UserId) =
        thoughtRepository.deleteAllByAuthorId(userId)
}
