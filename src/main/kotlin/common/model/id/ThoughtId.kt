package com.turnin.common.model.id

import com.turnin.common.validator.ValidatorException

class ThoughtIdValidationException(message: String) : ValidatorException(message)

@JvmInline
value class ThoughtId private constructor(val value: Long) {
    /**
     * 생각 ID VO
     *
     * @throws ValidatorException
     */
    companion object {
        operator fun invoke(value: Long): ThoughtId = ThoughtId(value)
    }

    init {
        validate()
    }

    private fun validate() {
        if (value <= 0) {
            throw ThoughtIdValidationException("생각 ID는 0이나 음수가 될 수 없습니다.")
        }
    }
}
