package com.turnin.domain.thought.domain.model

import com.turnin.common.model.UserName
import com.turnin.common.model.id.UserId

/**
 * 생각 상세 모델 (목록 조회용)
 *
 * @property thought 생각
 * @property author 작성자 정보
 */
data class ThoughtDetail(
    val thought: Thought,
    val author: ThoughtAuthor,
)

/**
 * 생각 작성자 정보
 *
 * @property userId 작성자 ID
 * @property userName 작성자 이름
 * @property profileImageUrl 작성자 프로필 사진 url
 */
data class ThoughtAuthor(
    val userId: UserId,
    val userName: UserName,
    val profileImageUrl: String?,
)
