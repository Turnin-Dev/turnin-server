package com.turnin.common.util.pagination.cursor

import io.ktor.client.request.get
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.junit.Test

class GetCursorPaginationParamsTest {
    @Test
    fun `Long 커서 - 커서와 페이지 크기 1을 입력하면 그대로 반환한다`() {
        // when
        val result = parse("?cursor=10&size=1") { getCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams(cursor = 10L, size = 1), result.getOrThrow())
    }

    @Test
    fun `Long 커서 - 기본 제한인 페이지 크기 25를 입력하면 그대로 반환한다`() {
        // when
        val result = parse("?size=25") { getCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams<Long>(cursor = null, size = 25), result.getOrThrow())
    }

    @Test
    fun `Long 커서 - 페이지 크기가 0이면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=0") { getCursorPaginationParams() }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `Long 커서 - 기본 제한에서 페이지 크기가 26이면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=26") { getCursorPaginationParams() }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `Long 커서 - 지정한 제한과 같은 페이지 크기면 그대로 반환한다`() {
        // when
        val result = parse("?size=10") { getCursorPaginationParams(sizeLimit = 10) }

        // then
        assertEquals(CursorPaginationParams<Long>(cursor = null, size = 10), result.getOrThrow())
    }

    @Test
    fun `Long 커서 - 지정한 제한을 넘는 페이지 크기면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=11") { getCursorPaginationParams(sizeLimit = 10) }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `Long 커서 - 페이지 크기가 없으면 IllegalArgumentException이 발생한다`() {
        // when
        val result = parse("?cursor=10") { getCursorPaginationParams() }

        // then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `Long 커서 - 페이지 크기가 숫자가 아니면 IllegalArgumentException이 발생한다`() {
        // when
        val result = parse("?size=abc") { getCursorPaginationParams() }

        // then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `Long 커서 - 커서가 비어 있으면 커서 없이 반환한다`() {
        // when
        val result = parse("?cursor=%20&size=10") { getCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams<Long>(cursor = null, size = 10), result.getOrThrow())
    }

    @Test
    fun `Long 커서 - 커서가 숫자가 아니면 커서 없이 반환한다`() {
        // when
        val result = parse("?cursor=abc&size=10") { getCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams<Long>(cursor = null, size = 10), result.getOrThrow())
    }

    @Test
    fun `String 커서 - 커서와 기본 제한인 페이지 크기 30을 입력하면 그대로 반환한다`() {
        // when
        val result = parse("?cursor=abc&size=30") { getStringCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams(cursor = "abc", size = 30), result.getOrThrow())
    }

    @Test
    fun `String 커서 - 기본 제한에서 페이지 크기가 31이면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=31") { getStringCursorPaginationParams() }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `String 커서 - 지정한 제한을 넘는 페이지 크기면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=11") { getStringCursorPaginationParams(sizeLimit = 10) }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `String 커서 - 페이지 크기 1을 입력하면 그대로 반환한다`() {
        // when
        val result = parse("?size=1") { getStringCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams<String>(cursor = null, size = 1), result.getOrThrow())
    }

    @Test
    fun `String 커서 - 페이지 크기가 0이면 BadRequestException이 발생한다`() {
        // when
        val result = parse("?size=0") { getStringCursorPaginationParams() }

        // then
        assertIs<BadRequestException>(result.exceptionOrNull())
    }

    @Test
    fun `String 커서 - 페이지 크기가 없으면 IllegalArgumentException이 발생한다`() {
        // when
        val result = parse("?cursor=abc") { getStringCursorPaginationParams() }

        // then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `String 커서 - 커서가 비어 있으면 커서 없이 반환한다`() {
        // when
        val result = parse("?cursor=%20&size=10") { getStringCursorPaginationParams() }

        // then
        assertEquals(CursorPaginationParams<String>(cursor = null, size = 10), result.getOrThrow())
    }

    /** 쿼리 문자열로 요청을 보내고 라우트 안에서 [block]을 실행한 결과를 돌려준다. */
    private fun <T> parse(query: String, block: RoutingContext.() -> T): Result<T> {
        var result: Result<T>? = null
        testApplication {
            routing {
                get("/") {
                    result = runCatching { block() }
                    call.respondText("")
                }
            }
            client.get("/$query")
        }
        return result!!
    }
}
