package com.turnin.domain.thought.domain.repository

import com.turnin.common.db.DatabaseException.DuplicatedDataException
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.MyThought
import com.turnin.domain.thought.domain.model.Thought
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtDeleteTarget
import com.turnin.domain.thought.domain.model.ThoughtDetail
import com.turnin.domain.thought.domain.model.WrittenThought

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
     * 게시물(사용자 키워드)에 달린 생각 목록을 최신순으로 조회한다.
     *
     * 숨김 처리된 생각, 비활성화된 작성자의 생각, 조회자 본인의 생각(`myThought`로 따로 제공)은 제외한다.
     *
     * @param currentUserId 현재 조회 요청한 사용자 ID
     * @param userKeywordId 사용자 키워드(게시물) ID
     * @param cursor 이 ID보다 작은(이전에 작성된) 생각부터 조회한다. `null`이면 처음부터 조회한다.
     * @param size 조회할 개수
     * @param excludeBlockedAuthors 조회자와 차단 관계인 작성자의 생각을 제외할지 여부 (게시물 작성자가 조회하면 `false`)
     *
     * @return [ThoughtDetail] 목록
     */
    suspend fun findVisibleDetails(
        currentUserId: UserId,
        userKeywordId: UserKeywordId,
        cursor: ThoughtId?,
        size: Int,
        excludeBlockedAuthors: Boolean,
    ): List<ThoughtDetail>

    /**
     * 작성자가 남긴 생각 목록을 최신순으로 조회한다. (내가 남긴 생각 목록)
     *
     * 숨김 처리된 생각과 볼 수 없는 게시물에 남긴 생각도 포함한다.
     * 게시물이 삭제되었거나 볼 수 없으면(숨김, 게시물 작성자 비활성화, 차단 관계) 게시물 정보([WrittenThought.target])는 `null`이다.
     *
     * @param authorId 생각 작성자 ID
     * @param cursor 이 ID보다 작은(이전에 작성된) 생각부터 조회한다. `null`이면 처음부터 조회한다.
     * @param size 조회할 개수
     *
     * @return [WrittenThought] 목록
     */
    suspend fun findWritten(
        authorId: UserId,
        cursor: ThoughtId?,
        size: Int,
    ): List<WrittenThought>

    /**
     * 사용자가 게시물에 남긴 생각을 조회한다. (숨김 처리된 생각 포함)
     *
     * @param userKeywordId 사용자 키워드(게시물) ID
     * @param authorId 생각 작성자 ID
     *
     * @return 남긴 생각이 있다면 [MyThought]를 반환하고, 없다면 `null`을 반환한다.
     */
    suspend fun findMine(
        userKeywordId: UserKeywordId,
        authorId: UserId,
    ): MyThought?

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
     * 삭제할 생각과 그 생각이 달린 게시물의 작성자를 조회한다. (신고 누적으로 숨김 처리된 생각 제외)
     *
     * 게시물이 삭제되었거나 숨김 처리된 경우에도 생각을 조회하며, 게시물 작성자는 `null`로 반환한다.
     *
     * @param thoughtId 생각 ID
     *
     * @return 생각이 있다면 [ThoughtDeleteTarget]을 반환하고, 없거나 숨김 처리되었다면 `null`을 반환한다.
     */
    suspend fun findDeleteTarget(thoughtId: ThoughtId): ThoughtDeleteTarget?

    /**
     * 생각을 삭제한다. (하드 삭제)
     *
     * 조회 이후 숨김 처리된 생각은 삭제하지 않는다. (숨김 처리 후 삭제하고 다시 작성하는 것을 방지)
     *
     * @param thoughtId 생각 ID
     *
     * @return 삭제했다면 `true`, 생각이 없거나 숨김 처리되어 삭제하지 않았다면 `false`를 반환한다.
     */
    suspend fun delete(thoughtId: ThoughtId): Boolean

    /**
     * 신고할 생각을 조회한다.
     *
     * 다른 사용자에게 보이는 생각만 신고할 수 있으므로, 신고 누적으로 숨김 처리된 생각과
     * 볼 수 없는 게시물(삭제, 숨김)에 달린 생각은 제외한다. (볼 수 없는 게시물의 생각은 작성자 본인에게만 보인다)
     *
     * @param thoughtId 생각 ID
     *
     * @return 신고할 수 있는 생각이 있다면 [Thought]를 반환하고, 없다면 `null`을 반환한다.
     */
    suspend fun findReportTarget(thoughtId: ThoughtId): Thought?

    /**
     * 생각을 숨김 처리한다. (신고 누적)
     *
     * 이미 숨김 처리된 생각은 숨김 시각을 바꾸지 않는다.
     *
     * @param thoughtId 생각 ID
     *
     * @return 숨김 처리했다면 `true`, 생각이 없거나 이미 숨김 처리되었다면 `false`를 반환한다.
     */
    suspend fun hide(thoughtId: ThoughtId): Boolean

    /**
     * 작성자가 남긴 생각을 전부 삭제한다. (계정 삭제)
     *
     * 작성자의 게시물에 다른 사용자가 남긴 생각은 생각 작성자의 글이므로 삭제하지 않는다.
     *
     * @param authorId 생각 작성자 ID
     */
    suspend fun deleteAllByAuthorId(authorId: UserId)
}
