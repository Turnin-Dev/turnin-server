package com.turnin.domain.thought.domain.message

/**
 * 생각 알림 메시지
 */
object ThoughtNotificationMessage {
    const val TITLE = "내 키워드에 새로운 생각이 더해졌어요"

    fun message(authorName: String, keywordName: String) = "${authorName}님이 [$keywordName]에 생각을 남겼어요"
}
