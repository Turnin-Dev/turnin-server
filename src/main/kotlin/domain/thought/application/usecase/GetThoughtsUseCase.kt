package com.turnin.domain.thought.application.usecase

import com.turnin.common.db.suspendTransaction
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.application.dto.ThoughtListDto
import com.turnin.domain.thought.application.dto.toDto
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException

/**
 * 생각 목록 조회
 *
 * 게시물(사용자 키워드)에 달린 생각 목록을 최신순으로 조회한다. (커서 기반 페이지네이션)
 *
 * - 숨김 처리된 생각, 비활성화된 작성자, 조회자와 차단 관계인 작성자의 생각은 제외한다.
 * - 단, 게시물 작성자가 조회하는 경우 차단 관계인 작성자의 생각도 노출한다. (차단 전에 달린 생각을 관리할 수 있도록)
 * - 첫 페이지에서는 조회자가 남긴 생각(`myThought`)을 함께 제공하며, 목록에서는 제외한다.
 *
 * @throws [ThoughtException.UserKeywordNotFound] 게시물이 없거나, 비활성화/차단 관계로 조회할 수 없는 경우
 */
class GetThoughtsUseCase(
    private val thoughtRepository: ThoughtRepository,
    private val userKeywordProvider: UserKeywordProvider,
) {
    /**
     * @param currentUserId 현재 조회 요청한 사용자 ID
     * @param userKeywordId 조회할 사용자 키워드(게시물) ID
     * @param cursor 커서 값 (생각 ID), `null`이면 첫 페이지
     * @param pageSize 페이지 크기
     *
     * @return [ThoughtListDto]
     */
    suspend operator fun invoke(
        currentUserId: UserId,
        userKeywordId: Long,
        cursor: Long?,
        pageSize: Int,
    ): ThoughtListDto = suspendTransaction {
        val userKeywordIdVO = UserKeywordId(userKeywordId)
        val cursorVO = cursor?.let { ThoughtId(it) }

        val target = userKeywordProvider.findThoughtTarget(currentUserId, userKeywordIdVO)
            ?: throw ThoughtException.UserKeywordNotFound()

        // 다음 페이지 존재 여부를 알기 위해 1개 더 조회한다.
        val thoughtsWithOneExtra = thoughtRepository.findVisibleDetails(
            currentUserId = currentUserId,
            userKeywordId = userKeywordIdVO,
            cursor = cursorVO,
            size = pageSize + 1,
            excludeBlockedAuthors = target.ownerId != currentUserId,
        )
        val hasNext = thoughtsWithOneExtra.size > pageSize
        val thoughts = thoughtsWithOneExtra.take(pageSize)

        val myThought = if (cursorVO == null) {
            thoughtRepository.findMine(userKeywordIdVO, currentUserId)
        } else {
            null
        }

        ThoughtListDto(
            items = thoughts.map { it.toDto() },
            nextCursor = if (hasNext) thoughts.last().thought.id.value else null,
            myThought = myThought?.toDto(),
        )
    }
}
