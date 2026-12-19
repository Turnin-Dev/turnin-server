package com.turnin.domain.thought.domain.model

import com.turnin.common.model.KeywordName
import com.turnin.common.model.id.UserId

/**
 * 생각을 남길 게시물(사용자 키워드) 정보
 *
 * @property ownerId 게시물 작성자 ID
 * @property keywordName 키워드 명
 * @property thoughtEnabled 생각 받기 여부
 */
data class ThoughtTarget(
    val ownerId: UserId,
    val keywordName: KeywordName,
    val thoughtEnabled: Boolean,
)
