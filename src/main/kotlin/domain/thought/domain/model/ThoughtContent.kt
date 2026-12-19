package com.turnin.domain.thought.domain.model

import com.turnin.common.validator.ValidatorException

class ThoughtContentValidationException(message: String) : ValidatorException(message)

@JvmInline
value class ThoughtContent private constructor(val value: String) {
    /**
     * 생각 내용 VO
     *
     * 앞뒤 공백을 제거한 내용으로 생성하며, 공백 제거 후 길이로 최대 글자 수([MAX_LENGTH])를 검증한다.
     *
     * @throws ValidatorException
     */
    companion object {
        const val MAX_LENGTH = 150

        operator fun invoke(value: String): ThoughtContent = ThoughtContent(value.trim())
    }

    init {
        validate()
    }

    private fun validate() {
        if (value.isBlank()) {
            throw ThoughtContentValidationException("생각 내용이 비어있습니다.")
        }
        if (value.length > MAX_LENGTH) {
            throw ThoughtContentValidationException("생각 내용은 ${MAX_LENGTH}자 이내여야 합니다.")
        }
    }
}
