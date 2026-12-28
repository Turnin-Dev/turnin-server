package com.turnin.domain.thought.application.usecase

import com.turnin.common.db.suspendTransaction
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserId
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException

/**
 * 생각 삭제
 *
 * 생각 작성자 또는 생각이 달린 게시물(사용자 키워드)의 작성자만 삭제할 수 있다.
 * 차단 관계여도 차단 전에 달린 생각은 각 사용자가 직접 삭제할 수 있다.
 * 게시물이 삭제되었거나 숨김 처리된 경우에는 생각 작성자만 삭제할 수 있다. (내가 남긴 생각 목록에서 삭제)
 *
 * @throws [ThoughtException.ThoughtNotFound] 생각이 없거나 신고 누적으로 숨김 처리된 경우(삭제 도중 숨김 처리된 경우 포함), 또는 생각 작성자도 게시물 작성자도 아닌 경우
 */
class DeleteThoughtUseCase(
    private val thoughtRepository: ThoughtRepository,
) {
    /**
     * @param requesterId 삭제를 요청한 사용자 ID
     * @param thoughtId 삭제할 생각 ID
     */
    suspend operator fun invoke(
        requesterId: UserId,
        thoughtId: Long,
    ): Unit = suspendTransaction {
        val thoughtIdVO = ThoughtId(thoughtId)

        val target = thoughtRepository.findDeleteTarget(thoughtIdVO)
            ?: throw ThoughtException.ThoughtNotFound()
        // 권한이 없을 때도 같은 예외를 던져, 볼 수 없는 생각(차단 관계 등)의 존재 여부를 드러내지 않는다.
        // 응답은 같고, 서버 경고 로그에만 권한 없음으로 남겨 반복 시도를 추적할 수 있게 한다.
        if (!target.canBeDeletedBy(requesterId)) {
            throw ThoughtException.ThoughtNotFound(
                message = "삭제 권한 없음 | requesterId=${requesterId.value}, thoughtId=$thoughtId",
            )
        }

        // 조회 이후 신고 누적으로 숨김 처리되면 삭제되지 않으므로, 성공으로 응답하지 않도록 삭제 여부를 확인한다.
        // (숨김 해제 시 삭제했다고 응답한 생각이 다시 노출되는 것을 방지. 동시에 먼저 삭제된 경우도 같은 예외로 처리한다)
        val isDeleted = thoughtRepository.delete(thoughtIdVO)
        if (!isDeleted) {
            throw ThoughtException.ThoughtNotFound(
                message = "삭제 도중 숨김 처리되었거나 이미 삭제됨 | requesterId=${requesterId.value}, thoughtId=$thoughtId",
            )
        }
    }
}
