package com.turnin.domain.thought.domain.repository

import com.turnin.common.db.DatabaseException.DuplicatedDataException
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent

interface ThoughtRepository {
    /**
     * 생각을 작성할 게시물과 작성자를 트랜잭션이 끝날 때까지 잠그고, 둘 다 활성 상태인지 확인한다.
     *
     * 작성 도중 게시물 삭제나 탈퇴가 먼저 완료되어, 정리가 끝난 뒤 생각이 다시 저장되는 것을 방지한다.
     * 생각 작성끼리는 서로 대기하지 않는다.
     *
     * ###### [create]와 같은 트랜잭션에서 먼저 호출해야 한다.
     *
     * @param userKeywordId 생각을 남길 사용자 키워드(게시물) ID
     * @param authorId 생각 작성자 ID
     *
     * @return 게시물과 작성자가 모두 활성 상태라면 `true`, 아니라면 `false`를 반환한다.
     */
    suspend fun lockActiveTarget(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): Boolean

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
