package com.turnin.domain.thought.presentation.route

import com.turnin.common.exception.common.CommonErrorCode
import com.turnin.common.model.id.ThoughtIdValidationException
import com.turnin.common.model.id.UserId
import com.turnin.common.route.Api
import com.turnin.common.util.pagination.cursor.CursorPage
import com.turnin.domain.thought.application.dto.MyThoughtDto
import com.turnin.domain.thought.application.dto.ThoughtAuthorDto
import com.turnin.domain.thought.application.dto.ThoughtDetailDto
import com.turnin.domain.thought.application.dto.ThoughtDto
import com.turnin.domain.thought.application.dto.ThoughtListDto
import com.turnin.domain.thought.application.dto.WrittenThoughtDto
import com.turnin.domain.thought.application.dto.WrittenThoughtTargetDto
import com.turnin.domain.thought.application.usecase.ThoughtUseCases
import com.turnin.domain.thought.domain.model.ThoughtContentValidationException
import com.turnin.domain.thought.exception.ThoughtErrorCode
import com.turnin.domain.thought.exception.ThoughtException
import com.turnin.domain.thought.presentation.dto.CreateThoughtRequest
import com.turnin.util.testDeleteEndpoint
import com.turnin.util.testGetEndpoint
import com.turnin.util.testPlugin
import com.turnin.util.testPostEndpoint
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

class ThoughtRouteTest {
    private val route = Api.V1.Thought
    private val usecase: ThoughtUseCases = mockk()

    @Test
    fun `생각 작성 - 성공 시 201과 생성된 생각을 반환한다`() = testApplication {
        coEvery { usecase.create(UserId(1L), any(), any()) } returns TestThoughtDto

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Created,
            responseValidator = {
                containsAll("\"id\":10", "\"userKeywordId\":3", "\"authorId\":1", "\"content\":\"생각 내용\"")
            },
        )
    }

    @Test
    fun `생각 작성 - 토큰의 사용자 ID와 경로의 게시물 ID, 바디의 내용을 유스케이스에 전달한다`() = testApplication {
        coEvery { usecase.create(UserId(1L), any(), any()) } returns TestThoughtDto

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = CreateThoughtRequest(content = "생각 내용"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Created,
            additionalAssertions = {
                coVerify(exactly = 1) { usecase.create(UserId(1L), 3L, "생각 내용") }
            },
        )
    }

    @Test
    fun `생각 작성 - 토큰 없이 요청 시 401 에러를 반환한다`() = testApplication {
        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = null,
            expectedStatus = HttpStatusCode.Unauthorized,
        )
    }

    @Test
    fun `생각 작성 - 게시물 ID가 숫자가 아니면 400 에러를 반환한다`() = testApplication {
        testPostEndpoint(
            endpoint = route.byUserKeyword("abc"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
        )
    }

    @Test
    fun `생각 작성 - 요청 바디에 내용이 없으면 400 에러를 반환한다`() = testApplication {
        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = mapOf("question" to "생각 내용"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                contains(CommonErrorCode.MalformedRequest.code)
            },
        )
    }

    @Test
    fun `생각 작성 - 내용 유효성 검사 실패 시 400 에러를 반환한다`() = testApplication {
        coEvery {
            usecase.create(UserId(1L), any(), any())
        } throws ThoughtContentValidationException("생각 내용이 비어있습니다.")

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = CreateThoughtRequest(content = " "),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                containsAll(CommonErrorCode.ValidationDefault.code, "생각 내용이 비어있습니다.")
            },
        )
    }

    @Test
    fun `생각 작성 - 본인 게시물에 생각을 남기면 400 에러를 반환한다`() = testApplication {
        val expectedException = ThoughtException.CannotWriteOnOwnUserKeyword()
        coEvery { usecase.create(UserId(1L), any(), any()) } throws expectedException

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                containsAll(
                    expectedException.errorCode.code,
                    expectedException.errorCode.description,
                )
            },
        )
    }

    @Test
    fun `생각 작성 - 생각 받기가 꺼진 게시물이면 403 에러를 반환한다`() = testApplication {
        val expectedException = ThoughtException.ThoughtDisabled()
        coEvery { usecase.create(UserId(1L), any(), any()) } throws expectedException

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Forbidden,
            responseValidator = {
                containsAll(
                    expectedException.errorCode.code,
                    expectedException.errorCode.description,
                )
            },
        )
    }

    @Test
    fun `생각 작성 - 게시물을 조회할 수 없으면 404 에러를 반환한다`() = testApplication {
        val expectedException = ThoughtException.UserKeywordNotFound()
        coEvery { usecase.create(UserId(1L), any(), any()) } throws expectedException

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NotFound,
            responseValidator = {
                containsAll(
                    expectedException.errorCode.code,
                    expectedException.errorCode.description,
                )
            },
        )
    }

    @Test
    fun `생각 작성 - 이미 생각을 남긴 게시물이면 409 에러를 반환한다`() = testApplication {
        val expectedException = ThoughtException.AlreadyWritten()
        coEvery { usecase.create(UserId(1L), any(), any()) } throws expectedException

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Conflict,
            responseValidator = {
                containsAll(
                    expectedException.errorCode.code,
                    expectedException.errorCode.description,
                )
            },
        )
    }

    @Test
    fun `생각 작성 - 남긴 생각이 숨김 처리된 게시물이면 409 에러와 구분된 에러 코드를 반환한다`() = testApplication {
        coEvery { usecase.create(UserId(1L), any(), any()) } throws ThoughtException.HiddenThoughtExists()

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Conflict,
            responseValidator = {
                contains("TH005")
            },
        )
    }

    @Test
    fun `생각 작성 - 예상하지 못한 예외 발생 시 500과 에러 바디를 반환한다`() = testApplication {
        coEvery { usecase.create(UserId(1L), any(), any()) } throws RuntimeException("unexpected error")

        testPostEndpoint(
            endpoint = route.byUserKeyword("3"),
            requestBody = TestCreateThoughtRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.InternalServerError,
            responseValidator = {
                contains("UEC001")
            },
        )
    }

    @Test
    fun `생각 목록 조회 - 성공 시 200과 생각 목록, 다음 커서, 내 생각을 반환한다`() = testApplication {
        coEvery { usecase.getThoughts(UserId(1L), 3L, null, 10) } returns TestThoughtListDto

        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.OK,
            responseValidator = {
                containsAll(
                    "\"thoughtId\":20",
                    "\"content\":\"남의 생각\"",
                    "\"userName\":\"작성자\"",
                    "\"nextCursor\":20",
                    "\"myThought\":{\"thoughtId\":5",
                    "\"isHidden\":true",
                )
            },
        )
    }

    @Test
    fun `생각 목록 조회 - 토큰의 사용자 ID와 경로의 게시물 ID, 커서와 페이지 크기를 유스케이스에 전달한다`() = testApplication {
        coEvery { usecase.getThoughts(UserId(1L), 3L, 20L, 5) } returns TestThoughtListDto

        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("cursor" to "20", "size" to "5"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.OK,
            additionalAssertions = {
                coVerify(exactly = 1) { usecase.getThoughts(UserId(1L), 3L, 20L, 5) }
            },
        )
    }

    @Test
    fun `생각 목록 조회 - 토큰 없이 요청 시 401 에러를 반환한다`() = testApplication {
        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = null,
            expectedStatus = HttpStatusCode.Unauthorized,
        )
    }

    @Test
    fun `생각 목록 조회 - 게시물 ID가 숫자가 아니면 400 에러를 반환한다`() = testApplication {
        testGetEndpoint(
            endpoint = route.byUserKeyword("abc"),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
        )
    }

    @Test
    fun `생각 목록 조회 - 페이지 크기가 25를 넘으면 400 에러를 반환한다`() = testApplication {
        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "26"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
        )
    }

    @Test
    fun `생각 목록 조회 - 페이지 크기가 25이면 200을 반환한다`() = testApplication {
        coEvery { usecase.getThoughts(UserId(1L), 3L, null, 25) } returns TestThoughtListDto

        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "25"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.OK,
        )
    }

    @Test
    fun `생각 목록 조회 - 게시물을 조회할 수 없으면 404 에러를 반환한다`() = testApplication {
        coEvery { usecase.getThoughts(UserId(1L), 3L, null, 10) } throws ThoughtException.UserKeywordNotFound()

        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NotFound,
            responseValidator = {
                contains(ThoughtErrorCode.UserKeywordNotFound.code)
            },
        )
    }

    @Test
    fun `생각 목록 조회 - 예상하지 못한 예외 발생 시 500과 에러 바디를 반환한다`() = testApplication {
        coEvery { usecase.getThoughts(UserId(1L), 3L, null, 10) } throws RuntimeException("unexpected error")

        testGetEndpoint(
            endpoint = route.byUserKeyword("3"),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.InternalServerError,
            responseValidator = {
                contains("UEC001")
            },
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 성공 시 200과 생각 목록, 게시물 정보, 다음 커서를 반환한다`() = testApplication {
        coEvery { usecase.getWrittenThoughts(UserId(2L), null, 10) } returns TestWrittenThoughtPage

        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.OK,
            responseValidator = {
                containsAll(
                    "\"thoughtId\":30",
                    "\"keywordName\":\"용기\"",
                    "\"content\":\"내 생각\"",
                    "\"target\":{\"userKeywordId\":3",
                    "\"userName\":\"작성자\"",
                    "\"nextCursor\":20",
                )
                custom { body, _ ->
                    val hidden = Json
                        .parseToJsonElement(body)
                        .jsonObject["items"]!!
                        .jsonArray
                        .single { it.jsonObject["thoughtId"]!!.jsonPrimitive.content == "20" }
                        .jsonObject
                    assertEquals("바다", hidden["keywordName"]!!.jsonPrimitive.content)
                    assertEquals(JsonNull, hidden["content"])
                    assertEquals("true", hidden["isHidden"]!!.jsonPrimitive.content)
                    assertEquals(JsonNull, hidden["target"])
                }
            },
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 토큰의 사용자 ID와 커서, 페이지 크기를 유스케이스에 전달한다`() = testApplication {
        coEvery { usecase.getWrittenThoughts(UserId(2L), 20L, 5) } returns TestWrittenThoughtPage

        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("cursor" to "20", "size" to "5"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.OK,
            additionalAssertions = {
                coVerify(exactly = 1) { usecase.getWrittenThoughts(UserId(2L), 20L, 5) }
            },
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 토큰 없이 요청 시 401 에러를 반환한다`() = testApplication {
        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = null,
            expectedStatus = HttpStatusCode.Unauthorized,
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 페이지 크기가 25를 넘으면 400 에러를 반환한다`() = testApplication {
        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("size" to "26"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.BadRequest,
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 페이지 크기가 25이면 200을 반환한다`() = testApplication {
        coEvery { usecase.getWrittenThoughts(UserId(2L), null, 25) } returns TestWrittenThoughtPage

        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("size" to "25"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.OK,
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 커서 유효성 검사 실패 시 400 에러를 반환한다`() = testApplication {
        coEvery {
            usecase.getWrittenThoughts(UserId(2L), 0L, 10)
        } throws ThoughtIdValidationException("invalid thought id")

        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("cursor" to "0", "size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                containsAll(CommonErrorCode.ValidationDefault.code, "invalid thought id")
            },
        )
    }

    @Test
    fun `내가 남긴 생각 목록 조회 - 예상하지 못한 예외 발생 시 500과 에러 바디를 반환한다`() = testApplication {
        coEvery { usecase.getWrittenThoughts(UserId(2L), null, 10) } throws RuntimeException("unexpected error")

        testGetEndpoint(
            endpoint = route.mine(),
            queryParameters = mapOf("size" to "10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "2",
            expectedStatus = HttpStatusCode.InternalServerError,
            responseValidator = {
                contains("UEC001")
            },
        )
    }

    @Test
    fun `생각 삭제 - 성공 시 204를 반환한다`() = testApplication {
        coEvery { usecase.delete(UserId(1L), any()) } just Runs

        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NoContent,
        )
    }

    @Test
    fun `생각 삭제 - 토큰의 사용자 ID와 경로의 생각 ID를 유스케이스에 전달한다`() = testApplication {
        coEvery { usecase.delete(UserId(1L), any()) } just Runs

        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NoContent,
            additionalAssertions = {
                coVerify(exactly = 1) { usecase.delete(UserId(1L), 10L) }
            },
        )
    }

    @Test
    fun `생각 삭제 - 토큰 없이 요청 시 401 에러를 반환한다`() = testApplication {
        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = null,
            expectedStatus = HttpStatusCode.Unauthorized,
        )
    }

    @Test
    fun `생각 삭제 - 생각 ID가 숫자가 아니면 400 에러를 반환한다`() = testApplication {
        testDeleteEndpoint(
            endpoint = route.byId("abc"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                contains(CommonErrorCode.MalformedRequest.code)
            },
        )
    }

    @Test
    fun `생각 삭제 - 생각 ID 유효성 검사 실패 시 400 에러를 반환한다`() = testApplication {
        coEvery { usecase.delete(UserId(1L), any()) } throws ThoughtIdValidationException("invalid thought id")

        testDeleteEndpoint(
            endpoint = route.byId("0"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
            responseValidator = {
                containsAll(CommonErrorCode.ValidationDefault.code, "invalid thought id")
            },
        )
    }

    @Test
    fun `생각 삭제 - 생각이 없거나 삭제 권한이 없으면 404 에러를 반환한다`() = testApplication {
        coEvery { usecase.delete(UserId(1L), any()) } throws ThoughtException.ThoughtNotFound()

        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NotFound,
            responseValidator = {
                contains(ThoughtErrorCode.ThoughtNotFound.code)
            },
        )
    }

    @Test
    fun `생각 삭제 - 예외에 로그용 메시지가 있어도 응답에는 포함하지 않는다`() = testApplication {
        coEvery {
            usecase.delete(UserId(1L), any())
        } throws ThoughtException.ThoughtNotFound(message = "log only message")

        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.NotFound,
            responseValidator = {
                containsAll(ThoughtErrorCode.ThoughtNotFound.code, ThoughtErrorCode.ThoughtNotFound.description)
                custom { body, _ -> assertFalse(body.contains("log only message")) }
            },
        )
    }

    @Test
    fun `생각 삭제 - 예상하지 못한 예외 발생 시 500과 에러 바디를 반환한다`() = testApplication {
        coEvery { usecase.delete(UserId(1L), any()) } throws RuntimeException("unexpected error")

        testDeleteEndpoint(
            endpoint = route.byId("10"),
            testPlugin = {
                testPlugin(
                    authRouting = { thoughtRoutes(route, usecase) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.InternalServerError,
            responseValidator = {
                contains("UEC001")
            },
        )
    }

    companion object {
        private val TestThoughtListDto = ThoughtListDto(
            items = listOf(
                ThoughtDetailDto(
                    thoughtId = 20L,
                    content = "남의 생각",
                    createdAt = 1000L,
                    author = ThoughtAuthorDto(userId = 4L, userName = "작성자", profileImageUrl = null),
                ),
            ),
            nextCursor = 20L,
            myThought = MyThoughtDto(thoughtId = 5L, content = null, isHidden = true, createdAt = 900L),
        )
        private val TestWrittenThoughtPage = CursorPage(
            items = listOf(
                WrittenThoughtDto(
                    thoughtId = 30L,
                    keywordName = "용기",
                    content = "내 생각",
                    isHidden = false,
                    createdAt = 1000L,
                    target = WrittenThoughtTargetDto(
                        userKeywordId = 3L,
                        owner = ThoughtAuthorDto(userId = 1L, userName = "작성자", profileImageUrl = null),
                    ),
                ),
                WrittenThoughtDto(
                    thoughtId = 20L,
                    keywordName = "바다",
                    content = null,
                    isHidden = true,
                    createdAt = 900L,
                    target = null,
                ),
            ),
            nextCursor = 20L,
        )
        private val TestCreateThoughtRequest = CreateThoughtRequest(content = "생각 내용")
        private val TestThoughtDto = ThoughtDto(
            id = 10L,
            userKeywordId = 3L,
            authorId = 1L,
            content = "생각 내용",
            createdAt = 1000L,
        )
    }
}
