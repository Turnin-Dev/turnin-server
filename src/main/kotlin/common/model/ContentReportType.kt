package com.turnin.common.model

/**
 * 콘텐츠 신고 대상 유형
 */
enum class ContentReportType {
    /** 핑퐁 질문 (제거된 기능, 지난 신고 기록 때문에 남김. 새 신고는 받지 않는다) */
    PING_PONG_QUESTION,

    /** 핑퐁 답변 (제거된 기능, 지난 신고 기록 때문에 남김. 새 신고는 받지 않는다) */
    PING_PONG_ANSWER,

    /** 다양한 생각 */
    THOUGHT,
}
