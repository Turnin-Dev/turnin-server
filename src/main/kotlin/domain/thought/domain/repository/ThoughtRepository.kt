package com.turnin.domain.thought.domain.repository

import com.turnin.common.db.DatabaseException.DuplicatedDataException
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent

interface ThoughtRepository {
    /**
     * 생각을 생성한다.
     *
     * @param userKeywordId 생각을 남길 사용자 키워드(게시물) ID
     * @param authorId 생각 작성자 ID
     * @param content 생각 내용
     *
     * @return 생성된 [Thought]를 반환한다.
     *
     * @exception DuplicatedDataException 동일 사용자가 동일 게시물에 이미 생각을 남긴 경우
     */
    suspend fun create(
        userKeywordId: UserKeywordId,
        authorId: UserId,
        content: ThoughtContent,
    ): Thought

    /**
     * 사용자가 게시물에 남긴 생각 중 신고 누적으로 숨김 처리된 생각이 있는지 확인한다.
     *
     * @param userKeywordId 사용자 키워드(게시물) ID
     * @param authorId 생각 작성자 ID
     *
     * @return 숨김 처리된 생각이 있다면 `true`, 없다면 `false`를 반환한다.
     */
    suspend fun existsHidden(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): Boolean

    /**
     * 사용자와 관련된 생각을 전부 삭제한다.
     *
     * - 사용자가 다른 게시물에 남긴 생각
     * - 사용자의 게시물(사용자 키워드)에 달린 모든 생각
     *
     * @param userId 사용자 ID
     */
    suspend fun deleteAllByUserId(userId: UserId)

    /**
     * 게시물(사용자 키워드)에 달린 생각을 전부 삭제한다.
     *
     * @param userKeywordId 사용자 키워드(게시물) ID
     */
    suspend fun deleteAllByUserKeywordId(userKeywordId: UserKeywordId)
}
