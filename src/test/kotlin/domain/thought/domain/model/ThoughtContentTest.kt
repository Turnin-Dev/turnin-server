package com.turnin.domain.thought.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.assertThrows

class ThoughtContentTest {
    @Test
    fun `생각 내용의 앞뒤 공백을 제거해 생성한다`() {
        // when
        val result = ThoughtContent(" \n나에게는 쉼이에요\t ")

        // then
        assertEquals("나에게는 쉼이에요", result.value)
    }

    @Test
    fun `생각 내용이 150자이면 정상적으로 생성된다`() {
        // given
        val content = "a".repeat(150)

        // when
        val result = ThoughtContent(content)

        // then
        assertEquals(150, result.value.length)
    }

    @Test
    fun `생각 내용이 151자이면 유효성 검사 예외가 발생한다`() {
        // given
        val tooLongContent = "a".repeat(151)

        // when, then
        assertThrows<ThoughtContentValidationException> {
            ThoughtContent(tooLongContent)
        }
    }

    @Test
    fun `앞뒤 공백을 제거한 내용이 150자이면 정상적으로 생성된다`() {
        // given
        val content = " " + "a".repeat(150) + " "

        // when
        val result = ThoughtContent(content)

        // then
        assertEquals(150, result.value.length)
    }

    @Test
    fun `생각 내용이 공백으로만 이루어져 있으면 유효성 검사 예외가 발생한다`() {
        // when, then
        assertThrows<ThoughtContentValidationException> {
            ThoughtContent(" \n\t")
        }
    }
}
