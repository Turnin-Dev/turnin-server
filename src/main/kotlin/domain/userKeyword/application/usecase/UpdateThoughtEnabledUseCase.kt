package com.turnin.domain.userKeyword.application.usecase

import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.domain.userKeyword.exception.UserKeywordException

/**
 * 생각 받기 설정 변경
 *
 * 생각 받기를 꺼도 이미 등록된 생각은 그대로 유지된다.
 *
 * @see invoke
 */
class UpdateThoughtEnabledUseCase(
    private val userKeywordRepository: UserKeywordRepository,
) {
    /**
     * 본인 게시물(사용자 키워드)의 생각 받기 여부를 변경한다.
     *
     * @param ownerId 사용자(요청자) ID
     * @param userKeywordId 사용자 키워드 ID
     * @param thoughtEnabled 생각 받기 여부
     *
     * @throws UserKeywordException.UpdateFailed 게시물이 없거나, 비활성화되었거나, 본인 게시물이 아닌 경우
     */
    suspend operator fun invoke(
        ownerId: UserId,
        userKeywordId: Long,
        thoughtEnabled: Boolean,
    ) {
        val updated = userKeywordRepository.updateThoughtEnabled(
            ownerId,
            UserKeywordId(userKeywordId),
            thoughtEnabled,
        )
        if (!updated) {
            throw UserKeywordException.UpdateFailed()
        }
    }
}
