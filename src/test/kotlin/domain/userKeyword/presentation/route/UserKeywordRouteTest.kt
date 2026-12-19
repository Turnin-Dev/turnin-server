package com.turnin.domain.userKeyword.presentation.route

import com.turnin.common.exception.ApiException
import com.turnin.common.exception.common.CommonErrorCode
import com.turnin.common.jwt.JWTTestDoubles
import com.turnin.common.model.id.KeywordId
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.common.route.Api
import com.turnin.domain.userKeyword.application.dto.CreateUserKeywordDto
import com.turnin.domain.userKeyword.application.dto.UserInfoDto
import com.turnin.domain.userKeyword.application.dto.UserKeywordDetailDto
import com.turnin.domain.userKeyword.application.dto.UserKeywordDto
import com.turnin.domain.userKeyword.application.dto.toDto
import com.turnin.domain.userKeyword.application.usecase.UserKeywordUseCases
import com.turnin.domain.userKeyword.domain.model.Description
import com.turnin.domain.userKeyword.exception.UserKeywordException
import com.turnin.domain.userKeyword.presentation.dto.CreateUserKeywordRequest
import com.turnin.domain.userKeyword.presentation.dto.UpdateThoughtEnabledRequest
import com.turnin.domain.userKeyword.presentation.dto.UpdateUserKeywordRequest
import com.turnin.domain.userKeyword.presentation.dto.UserKeywordsResponse
import com.turnin.domain.userKeyword.presentation.dto.toDto
import com.turnin.domain.userKeyword.presentation.dto.toResponse
import com.turnin.util.TestClientFactory.createTestClient
import com.turnin.util.testGetEndpoint
import com.turnin.util.testPatchEndpoint
import com.turnin.util.testPlugin
import com.turnin.util.testPostEndpoint
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Test

private class TestApiException(message: String) :
    ApiException(
        errorCode = CommonErrorCode.MalformedRequest,
        status = HttpStatusCode.InternalServerError,
        message = message,
    )

class UserKeywordRouteTest {
    private val userKeywordUseCases: UserKeywordUseCases = mockk()

    @Test
    fun `사용자 ID로 사용자 키워드 목록 조회 - 요청 성공 테스트`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        val itemCount = 2
        coEvery {
            userKeywordUseCases.get(TestUserId.value)
        } returns List(itemCount) { TestUserKeywordDto }

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val response = client.get(route.ROUTE) {
            url {
                parameters.append("userId", TestUserId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }
        val responseBody = response.bodyAsText()
        val userKeywords = Json.decodeFromString<UserKeywordsResponse>(responseBody)

        // then
        assertTrue(userKeywords.keywords.size == itemCount)
        assertTrue(responseBody.contains("${TestUserKeywordDto.userId}"))
        assertTrue(responseBody.contains("${TestUserKeywordDto.keywordId}"))
    }

    @Test
    fun `사용자 ID로 사용자 키워드 목록 조회 - 토큰 에러 발생 시 HTTP 상태코드 401을 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val itemCount = 2
        coEvery {
            userKeywordUseCases.get(TestUserId.value)
        } returns List(itemCount) { TestUserKeywordDto }

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val response = client.get(route.ROUTE) {
            url {
                parameters.append("userId", TestUserId.value.toString())
            }
            contentType(ContentType.Application.Json)
        }

        // then
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `사용자 ID로 사용자 키워드 목록 조회 - 알 수 없는 예외가 발생하는 경우 HTTP 상태코드 500을 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.get(TestUserId.value)
        } throws Exception("")

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val response = client.get(route.ROUTE) {
            url {
                parameters.append("userId", TestUserId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }

        // then
        assertEquals(HttpStatusCode.InternalServerError, response.status)
    }

    @Test
    fun `사용자 ID로 사용자 키워드 목록 조회 - 알려진 예외가 발생하는 경우 정해진 메시지를 반환할 수 있다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        val expectedMessage = "error!"
        val expectedException = TestApiException(expectedMessage)
        coEvery {
            userKeywordUseCases.get(TestUserId.value)
        } throws expectedException

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val response = client.get(route.ROUTE) {
            url {
                parameters.append("userId", TestUserId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }
        val responseBody = response.bodyAsText()

        // then
        assertEquals(expectedException.status, response.status)
        assertTrue(responseBody.contains(expectedException.errorCode.code))
    }

    @Test
    fun `사용자 키워드 생성 - 요청 성공 테스트`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.create(TestCreateUserKeywordDto)
        } returns TestUserKeywordDto

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.post(endpoint) {
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(TestCreateUserKeywordRequest)
        }
        val responseBody = response.bodyAsText()

        // then
        assertEquals(HttpStatusCode.Created, response.status)
        assertTrue(responseBody.contains("${TestUserKeywordDto.userId}"))
        assertTrue(responseBody.contains("${TestUserKeywordDto.keywordId}"))
    }

    @Test
    fun `사용자 키워드 생성 - 알 수 없는 예외가 발생하는 경우 HTTP 상태코드 500을 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.create(TestCreateUserKeywordDto)
        } throws Exception()

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.post(endpoint) {
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(TestCreateUserKeywordRequest)
        }

        // then
        assertEquals(HttpStatusCode.InternalServerError, response.status)
    }

    @Test
    fun `사용자 키워드 생성 - 알려진 예외가 발생하는 경우 정해진 메시지를 반환할 수 있다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        val expectedMessage = "error!"
        val expectedException = TestApiException(expectedMessage)
        coEvery {
            userKeywordUseCases.create(TestCreateUserKeywordDto)
        } throws expectedException

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.post(endpoint) {
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
            setBody(TestCreateUserKeywordRequest)
        }
        val responseBody = response.bodyAsText()

        // then
        assertEquals(expectedException.status, response.status)
        assertTrue(responseBody.contains(expectedException.errorCode.code))
    }

    @Test
    fun `사용자 키워드 수정 - 요청 성공 테스트`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        coEvery {
            userKeywordUseCases.update(TestUserId.value, TestUpdateUserKeywordRequest.toDto())
        } returns Unit

        // when, then
        testPatchEndpoint(
            endpoint = route.ROUTE,
            requestBody = TestUpdateUserKeywordRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = TestUserId.value.toString(),
            expectedStatus = HttpStatusCode.OK,
        )
    }

    @Test
    fun `사용자 키워드 수정 - 수정 실패한 경우 HTTP 상태코드 404를 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val expectedException = UserKeywordException.UpdateFailed()
        coEvery {
            userKeywordUseCases.update(TestUserId.value, TestUpdateUserKeywordRequest.toDto())
        } throws expectedException

        // when, then
        testPatchEndpoint(
            endpoint = route.ROUTE,
            requestBody = TestUpdateUserKeywordRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = TestUserId.value.toString(),
            expectedStatus = expectedException.status,
            responseValidator = {
                contains(expectedException.errorCode.code)
                contains(expectedException.errorCode.description)
            },
        )
    }

    @Test
    fun `사용자 키워드 수정 - 알 수 없는 예외가 발생하는 경우 HTTP 상태코드 500을 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        coEvery {
            userKeywordUseCases.update(TestUserId.value, TestUpdateUserKeywordRequest.toDto())
        } throws Exception()

        // when, then
        testPatchEndpoint(
            endpoint = route.ROUTE,
            requestBody = TestUpdateUserKeywordRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = TestUserId.value.toString(),
            expectedStatus = HttpStatusCode.InternalServerError,
        )
    }

    @Test
    fun `사용자 키워드 수정 - 알려진 예외가 발생하는 경우 정해진 메시지를 반환할 수 있다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val expectedMessage = "error!"
        val expectedException = TestApiException(expectedMessage)
        coEvery {
            userKeywordUseCases.update(TestUserId.value, TestUpdateUserKeywordRequest.toDto())
        } throws expectedException

        // when, then
        testPatchEndpoint(
            endpoint = route.ROUTE,
            requestBody = TestUpdateUserKeywordRequest,
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = TestUserId.value.toString(),
            expectedStatus = expectedException.status,
            responseValidator = {
                contains(expectedException.errorCode.code)
                contains(expectedException.errorCode.description)
            },
        )
    }

    @Test
    fun `생각 받기 설정 변경 - 성공 시 200을 반환하고 토큰의 사용자 ID, 게시물 ID, 설정값을 전달한다`() = testApplication {
        val route = Api.V1.UserKeyword
        coEvery { userKeywordUseCases.updateThoughtEnabled(UserId(1L), any(), any()) } returns Unit

        testPatchEndpoint(
            endpoint = route.byId("3"),
            requestBody = UpdateThoughtEnabledRequest(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.OK,
            additionalAssertions = {
                coVerify(exactly = 1) { userKeywordUseCases.updateThoughtEnabled(UserId(1L), 3L, false) }
            },
        )
    }

    @Test
    fun `생각 받기 설정 변경 - 토큰 없이 요청 시 401 에러를 반환한다`() = testApplication {
        val route = Api.V1.UserKeyword

        testPatchEndpoint(
            endpoint = route.byId("3"),
            requestBody = UpdateThoughtEnabledRequest(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = null,
            expectedStatus = HttpStatusCode.Unauthorized,
        )
    }

    @Test
    fun `생각 받기 설정 변경 - 게시물 ID가 숫자가 아니면 400 에러를 반환한다`() = testApplication {
        val route = Api.V1.UserKeyword

        testPatchEndpoint(
            endpoint = route.byId("abc"),
            requestBody = UpdateThoughtEnabledRequest(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.BadRequest,
        )
    }

    @Test
    fun `생각 받기 설정 변경 - 요청 바디에 설정값이 없으면 400 에러를 반환한다`() = testApplication {
        val route = Api.V1.UserKeyword

        testPatchEndpoint(
            endpoint = route.byId("3"),
            requestBody = mapOf("enabled" to "false"),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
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
    fun `생각 받기 설정 변경 - 변경할 게시물이 없으면 404 에러를 반환한다`() = testApplication {
        val route = Api.V1.UserKeyword
        val expectedException = UserKeywordException.UpdateFailed()
        coEvery { userKeywordUseCases.updateThoughtEnabled(UserId(1L), any(), any()) } throws expectedException

        testPatchEndpoint(
            endpoint = route.byId("3"),
            requestBody = UpdateThoughtEnabledRequest(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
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
    fun `생각 받기 설정 변경 - 예상하지 못한 예외 발생 시 500과 에러 바디를 반환한다`() = testApplication {
        val route = Api.V1.UserKeyword
        val expectedException = TestApiException("error!")
        coEvery { userKeywordUseCases.updateThoughtEnabled(UserId(1L), any(), any()) } throws expectedException

        testPatchEndpoint(
            endpoint = route.byId("3"),
            requestBody = UpdateThoughtEnabledRequest(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.InternalServerError,
            responseValidator = {
                containsAll(
                    expectedException.errorCode.code,
                    expectedException.errorCode.description,
                )
            },
        )
    }

    @Test
    fun `사용자 키워드 생성 - 생각 받기 여부를 생략하면 켜진 상태로 전달한다`() = testApplication {
        val route = Api.V1.UserKeyword
        coEvery { userKeywordUseCases.create(any()) } returns TestUserKeywordDto

        testPostEndpoint(
            endpoint = route.ROUTE,
            requestBody = RequestWithoutThoughtEnabled(
                userId = 1L,
                keywordName = "keyword",
                description = "hello",
            ),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Created,
            additionalAssertions = {
                coVerify(exactly = 1) { userKeywordUseCases.create(match { it.thoughtEnabled }) }
            },
        )
    }

    @Test
    fun `사용자 키워드 생성 - 생각 받기를 끄면 꺼진 상태로 전달한다`() = testApplication {
        val route = Api.V1.UserKeyword
        coEvery { userKeywordUseCases.create(any()) } returns TestUserKeywordDto

        testPostEndpoint(
            endpoint = route.ROUTE,
            requestBody = TestCreateUserKeywordRequest.copy(thoughtEnabled = false),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = "1",
            expectedStatus = HttpStatusCode.Created,
            additionalAssertions = {
                coVerify(exactly = 1) { userKeywordUseCases.create(match { !it.thoughtEnabled }) }
            },
        )
    }

    @Test
    fun `사용자 키워드 삭제 - 요청 성공 테스트`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.delete(TestUserId, TestUserKeywordId)
        } returns true

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.delete(endpoint) {
            url {
                parameters.append("ownerId", TestUserId.value.toString())
                parameters.append("userKeywordId", TestUserKeywordId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }

        // then
        assertEquals(HttpStatusCode.NoContent, response.status)
    }

    @Test
    fun `사용자 키워드 삭제 - 삭제 실패한 경우 HTTP 상태코드 404를 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.delete(TestUserId, TestUserKeywordId)
        } returns false

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.delete(endpoint) {
            url {
                parameters.append("ownerId", TestUserId.value.toString())
                parameters.append("userKeywordId", TestUserKeywordId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }

        // then
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun `사용자 키워드 삭제 - 알 수 없는 예외가 발생하는 경우 HTTP 상태코드 500을 반환한다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        coEvery {
            userKeywordUseCases.delete(TestUserId, TestUserKeywordId)
        } throws Exception()

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.delete(endpoint) {
            url {
                parameters.append("ownerId", TestUserId.value.toString())
                parameters.append("userKeywordId", TestUserKeywordId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }

        // then
        assertEquals(HttpStatusCode.InternalServerError, response.status)
    }

    @Test
    fun `사용자 키워드 삭제 - 알려진 예외가 발생하는 경우 정해진 메시지를 반환할 수 있다`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        val client = createTestClient()
        val token = JWTTestDoubles.getMockJWTToken(TestUserId.value.toString())
        val expectedMessage = "error!"
        val expectedException = TestApiException(expectedMessage)
        coEvery {
            userKeywordUseCases.delete(TestUserId, TestUserKeywordId)
        } throws expectedException

        testPlugin(
            authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
        )

        // when
        val endpoint = route.ROUTE
        val response = client.delete(endpoint) {
            url {
                parameters.append("ownerId", TestUserId.value.toString())
                parameters.append("userKeywordId", TestUserKeywordId.value.toString())
            }
            header(HttpHeaders.Authorization, "Bearer ${token.accessToken}")
            contentType(ContentType.Application.Json)
        }
        val responseBody = response.bodyAsText()

        // then
        assertEquals(expectedException.status, response.status)
        assertTrue(responseBody.contains(expectedException.errorCode.code))
    }

    @Test
    fun `사용자 키워드 상세 정보 조회 - 성공 테스트`() = testApplication {
        // given
        val route = Api.V1.UserKeyword
        coEvery {
            userKeywordUseCases.getDetail(TestUserId.value, TestUserKeywordId.value)
        } returns TestUserKeywordDetailDto

        // when, then
        testGetEndpoint(
            endpoint = route.detail(TestUserKeywordId.value.toString()),
            queryParameters = mapOf("withUserInfo" to "true"),
            testPlugin = {
                testPlugin(
                    authRouting = { userKeywordRoutes(route, userKeywordUseCases) },
                )
            },
            tokenSubject = TestUserId.value.toString(),
            expectedStatus = HttpStatusCode.OK,
            responseValidator = {
                val expectedResponse = Json.encodeToString(TestUserKeywordDetailDto.toResponse())
                containsAll(expectedResponse)
            },
        )
    }

    /** 생각 받기 설정이 추가되기 전 앱이 보내는 요청 바디 */
    @Serializable
    private data class RequestWithoutThoughtEnabled(
        val userId: Long,
        val keywordName: String,
        val description: String,
    )

    companion object {
        private val TestUserId = UserId(1L)
        private val TestKeywordId = KeywordId(1L)
        private val TestUserKeywordId = UserKeywordId(1L)
        private val TestDescription = Description("hello")
        private const val TEST_KEYWORD = "keyword"
        private val TestUserKeywordDto = UserKeywordDto(
            id = TestUserKeywordId.value,
            keywordId = TestKeywordId.value,
            keywordName = TEST_KEYWORD,
            userId = TestUserId.value,
            description = TestDescription.value,
            createdAt = 1000,
            updatedAt = 1000,
        )
        private val TestCreateUserKeywordDto = CreateUserKeywordDto(
            userId = TestUserId,
            keywordName = TEST_KEYWORD,
            description = TestDescription.toDto(),
        )
        private val TestCreateUserKeywordRequest = CreateUserKeywordRequest(
            userId = TestUserId.value,
            keywordName = TEST_KEYWORD,
            description = TestDescription.value,
        )
        private val TestUpdateUserKeywordRequest = UpdateUserKeywordRequest(
            userKeywordId = TestUserKeywordId.value,
            keywordName = "newKeywordName",
            description = "newDescription",
        )
        private val TestUserKeywordDetailDto = UserKeywordDetailDto(
            userKeywordId = TestUserKeywordId.value,
            keywordId = 1L,
            keywordName = "keyword",
            description = "description",
            userInfo = UserInfoDto(
                userId = 1L,
                userName = "user",
                profileImageUrl = "https://image.com/image.jpg",
            ),
            thoughtEnabled = true,
            createdAt = 1000,
            updatedAt = 1000,
        )
    }
}
