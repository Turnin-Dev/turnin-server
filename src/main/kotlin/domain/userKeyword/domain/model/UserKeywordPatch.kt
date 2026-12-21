package com.turnin.domain.userKeyword.domain.model

import com.turnin.common.model.id.UserKeywordId

/**
 * 사용자 키워드 수정 모델 (키워드 자체는 수정할 수 없다)
 *
 * @property userKeywordId 사용자 키워드 ID
 * @property description 키워드 내용
 */
data class UserKeywordPatch(
    val userKeywordId: UserKeywordId,
    val description: Description,
)
