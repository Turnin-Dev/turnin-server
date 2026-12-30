package com.turnin.domain.thought.application.usecase

import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.common.util.pagination.cursor.CursorPage
import com.turnin.domain.thought.application.dto.WrittenThoughtDto
import com.turnin.domain.thought.application.dto.toDto
import com.turnin.domain.thought.domain.repository.ThoughtRepository

/**
 * 내가 남긴 생각 목록 조회
 *
 * 내가 남긴 생각 목록을 최신순으로 조회한다. (커서 기반 페이지네이션)
 *
 * - 숨김 처리된 생각과 볼 수 없는 게시물에 남긴 생각도 포함한다. (내가 남긴 글이므로 본인에게는 보인다)
 * - 게시물을 볼 수 없으면 게시물 정보(`target`)는 `null`이다.
 */
class GetWrittenThoughtsUseCase(
    private val thoughtRepository: ThoughtRepository,
) {
    /**
     * @param currentUserId 현재 조회 요청한 사용자 ID
     * @param cursor 커서 값 (생각 ID), `null`이면 첫 페이지
     * @param pageSize 페이지 크기
     *
     * @return [CursorPage]
     */
    suspend operator fun invoke(
        currentUserId: UserId,
        cursor: Long?,
        pageSize: Int,
    ): CursorPage<WrittenThoughtDto, Long> {
        val cursorVO = cursor?.let { ThoughtId(it) }

        // 다음 페이지 존재 여부를 알기 위해 1개 더 조회한다.
        val thoughtsWithOneExtra = thoughtRepository.findWritten(
            authorId = currentUserId,
            cursor = cursorVO,
            size = pageSize + 1,
        )
        val hasNext = thoughtsWithOneExtra.size > pageSize
        val thoughts = thoughtsWithOneExtra.take(pageSize)

        return CursorPage(
            items = thoughts.map { it.toDto() },
            nextCursor = if (hasNext) thoughts.last().id.value else null,
        )
    }
}
