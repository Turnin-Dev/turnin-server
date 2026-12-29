package com.turnin.domain.thought.domain.model

import com.turnin.common.model.KeywordName
import com.turnin.common.model.id.ThoughtId
import com.turnin.common.model.id.UserKeywordId

/**
 * 내가 남긴 생각 (내가 남긴 생각 목록 조회용)
 *
 * 생각을 남긴 게시물(사용자 키워드)이 삭제되었거나 볼 수 없어도 생각은 작성자 본인에게 보인다.
 *
 * @property id 생각 ID
 * @property keywordName 생각을 남긴 게시물의 키워드 명 (게시물을 볼 수 없어도 제공)
 * @property content 생각 내용 (신고 누적으로 숨김 처리된 경우 `null`)
 * @property isHidden 신고 누적으로 숨김 처리되었는지 여부
 * @property createdAt 생성 일자
 * @property target 생각을 남긴 게시물 (게시물을 볼 수 없으면 `null`)
 */
data class WrittenThought(
    val id: ThoughtId,
    val keywordName: KeywordName,
    val content: ThoughtContent?,
    val isHidden: Boolean,
    val createdAt: Long,
    val target: WrittenThoughtTarget?,
)

/**
 * 생각을 남긴 게시물(사용자 키워드) 정보
 *
 * @property userKeywordId 사용자 키워드(게시물) ID
 * @property owner 게시물 작성자 정보
 */
data class WrittenThoughtTarget(
    val userKeywordId: UserKeywordId,
    val owner: ThoughtAuthor,
)
