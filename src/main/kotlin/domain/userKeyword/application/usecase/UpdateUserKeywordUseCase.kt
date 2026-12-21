package com.turnin.domain.userKeyword.application.usecase

import com.turnin.common.model.id.UserId
import com.turnin.domain.userKeyword.application.dto.UserKeywordPatchDto
import com.turnin.domain.userKeyword.application.dto.toDomain
import com.turnin.domain.userKeyword.domain.repository.UserKeywordRepository
import com.turnin.domain.userKeyword.exception.UserKeywordException

/**
 * 사용자 키워드 내용 수정
 *
 * 게시물에 달린 생각이 다른 주제에 연결되지 않도록, 키워드 자체는 수정할 수 없다. (변경하려면 삭제 후 새로 생성)
 *
 * @see invoke
 */
class UpdateUserKeywordUseCase(
    private val userKeywordRepository: UserKeywordRepository,
) {
    /**
     * 본인 게시물(사용자 키워드)의 내용을 수정한다.
     *
     * @param ownerId 사용자 ID
     * @param patch [UserKeywordPatchDto] 사용자 키워드 수정 DTO
     *
     * @throws UserKeywordException.UpdateFailed 게시물이 없거나, 비활성화되었거나, 본인 게시물이 아닌 경우
     */
    suspend operator fun invoke(
        ownerId: Long,
        patch: UserKeywordPatchDto,
    ) {
        val updated = userKeywordRepository.update(UserId(ownerId), patch.toDomain())
        if (!updated) {
            throw UserKeywordException.UpdateFailed()
        }
    }
}
