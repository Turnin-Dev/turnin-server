package com.turnin.domain.pingPong.domain.model

/**
 * 핑퐁 상세 모델 (목록 조회용)
 *
 * @property pingPong 핑퐁
 * @property questioner 질문자 정보
 * @property answer 답변 (답변이 없거나 숨김 처리된 경우 `null`)
 * @property isAnswerHidden 답변 숨김 여부 (답변이 신고 누적으로 숨김 처리되었는지 여부, 숨김 답변이 남아 있는 동안 새 답변을 등록할 수 없다)
 */
data class PingPongDetail(
    val pingPong: PingPong,
    val questioner: PingPongQuestioner,
    val answer: PingPongAnswer?,
    val isAnswerHidden: Boolean,
)
