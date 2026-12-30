package com.turnin.domain.thought.presentation.route

import com.turnin.common.exception.common.CommonErrorCode
import com.turnin.common.plugin.AuthenticatedRoute
import com.turnin.common.route.Api
import com.turnin.common.util.pagination.cursor.CursorPage
import com.turnin.common.util.pagination.cursor.getCursorPaginationParams
import com.turnin.common.util.pagination.cursor.toResponse
import com.turnin.common.validator.inputValidationAndReturn
import com.turnin.domain.thought.application.usecase.ThoughtUseCases
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.exception.ThoughtErrorCode
import com.turnin.domain.thought.presentation.dto.CreateThoughtRequest
import com.turnin.domain.thought.presentation.dto.ThoughtListResponse
import com.turnin.domain.thought.presentation.dto.ThoughtResponse
import com.turnin.domain.thought.presentation.dto.WrittenThoughtResponse
import com.turnin.domain.thought.presentation.dto.toResponse
import io.github.smiley4.ktoropenapi.config.RouteConfig
import io.github.smiley4.ktoropenapi.delete
import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.post
import io.github.smiley4.ktoropenapi.route
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond

fun AuthenticatedRoute.thoughtRoutes(route: Api.V1.Thought, usecase: ThoughtUseCases) {
    route({
        tags = setOf(route.TAG)
        description = "Thought API"
    }) {
        post(route.byUserKeyword(pathParam = "{userKeywordId}"), { createThoughtDocs() }) {
            val userKeywordIdParam = call.parameters["userKeywordId"]
                ?.toLongOrNull()
                .inputValidationAndReturn("사용자 키워드 ID")
            val authorId = extractUserIdWithToken()
            val createThoughtRequest = call.receive<CreateThoughtRequest>()
            val thoughtDto = usecase.create(
                authorId,
                userKeywordIdParam,
                createThoughtRequest.content,
            )
            call.respond(HttpStatusCode.Created, thoughtDto.toResponse())
        }

        get(route.byUserKeyword(pathParam = "{userKeywordId}"), { getThoughtsDocs() }) {
            val userKeywordIdParam = call.parameters["userKeywordId"]
                ?.toLongOrNull()
                .inputValidationAndReturn("사용자 키워드 ID")
            val currentUserId = extractUserIdWithToken()
            val params = getCursorPaginationParams()
            val thoughtListDto = usecase.getThoughts(
                currentUserId,
                userKeywordIdParam,
                params.cursor,
                params.size,
            )
            call.respond(HttpStatusCode.OK, thoughtListDto.toResponse())
        }

        get(route.mine(), { getWrittenThoughtsDocs() }) {
            val currentUserId = extractUserIdWithToken()
            val params = getCursorPaginationParams()
            val cursorPage = usecase.getWrittenThoughts(currentUserId, params.cursor, params.size)
            call.respond(HttpStatusCode.OK, cursorPage.toResponse { it.toResponse() })
        }

        delete(route.byId(pathParam = "{thoughtId}"), { deleteThoughtDocs() }) {
            val thoughtIdParam = call.parameters["thoughtId"]
                ?.toLongOrNull()
                .inputValidationAndReturn("생각 ID")
            val requesterId = extractUserIdWithToken()
            usecase.delete(requesterId, thoughtIdParam)
            call.respond(HttpStatusCode.NoContent)
        }
    }
}

private fun RouteConfig.createThoughtDocs() {
    summary = "생각 작성"
    description = """
        다른 사용자의 게시물(사용자 키워드)에 생각을 남긴다.

        - 앞뒤 공백을 제거해 저장하며, 공백을 제거한 내용은 1~${ThoughtContent.MAX_LENGTH}자여야 한다.
        - 동일 게시물에는 생각을 1개만 남길 수 있다. (삭제 후 재작성 가능, 신고 누적으로 숨김 처리되면 재작성 불가)
        - 생각 받기가 꺼진 게시물에는 남길 수 없다. (게시물 상세 조회의 `thoughtEnabled`로 확인)
        - 등록 시 게시물 작성자에게 `THOUGHT` 알림을 전송한다. (딥링크 데이터는 알림 목록 조회 API 참고)
    """.trimIndent()
    request {
        pathParameter<Long>("userKeywordId") {
            description = "생각을 남길 사용자 키워드(게시물) ID"
        }
        body<CreateThoughtRequest> {
            description = "생각 작성 요청 바디"
            example("CreateThoughtRequest") {
                value = CreateThoughtRequest.sample
            }
        }
    }
    response {
        code(HttpStatusCode.Created) {
            body<ThoughtResponse> {
                description = "생성된 생각"
                example("ThoughtResponse") {
                    value = ThoughtResponse.sample
                }
            }
        }
        code(HttpStatusCode.BadRequest) {
            description = """
                생각이 비어있거나 최대 글자 수를 초과한 경우 (`${CommonErrorCode.ValidationDefault.code}`)

                - UI 메시지: "생각은 1자 이상 ${ThoughtContent.MAX_LENGTH}자 이하로 적어주세요."

                게시물 ID가 0 이하인 경우 (`${CommonErrorCode.ValidationDefault.code}`),
                요청 바디 또는 게시물 ID 형식이 잘못된 경우 (`${CommonErrorCode.MalformedRequest.code}`)

                - UI 메시지: "요청을 처리할 수 없어요. 잠시 후 다시 시도해 주세요."

                본인 게시물에 생각을 남기려는 경우 (`${ThoughtErrorCode.CannotWriteOnOwnUserKeyword.code}`)

                - UI 메시지: "내 게시물에는 생각을 남길 수 없어요."
            """.trimIndent()
        }
        code(HttpStatusCode.Forbidden) {
            description = """
                생각 받기가 꺼진 게시물인 경우 (`${ThoughtErrorCode.ThoughtDisabled.code}`)

                - UI 메시지: "생각을 받지 않는 게시물이에요."
            """.trimIndent()
        }
        code(HttpStatusCode.NotFound) {
            description = """
                게시물을 조회할 수 없는 경우 (존재하지 않음, 비활성화, 차단 관계) (`${ThoughtErrorCode.UserKeywordNotFound.code}`)

                - UI 메시지: "삭제되었거나 볼 수 없는 게시물이에요."
            """.trimIndent()
        }
        code(HttpStatusCode.Conflict) {
            description = """
                이미 생각을 남긴 게시물인 경우 (`${ThoughtErrorCode.AlreadyWritten.code}`)

                - UI 메시지: "이미 생각을 남긴 게시물이에요."

                남긴 생각이 신고 누적으로 숨김 처리된 게시물인 경우 (`${ThoughtErrorCode.HiddenThoughtExists.code}`)

                - UI 메시지: "운영 정책에 따라 숨겨진 생각이 있어 다시 남길 수 없어요."
            """.trimIndent()
        }
    }
}

private fun RouteConfig.getThoughtsDocs() {
    summary = "생각 목록 조회"
    description = """
        게시물(사용자 키워드)에 달린 생각 목록을 최신순으로 조회한다. (커서 기반 페이지네이션)

        - 신고 누적으로 숨김 처리된 생각, 탈퇴한 작성자, 조회자와 차단 관계인 작성자의 생각은 목록에서 제외된다.
        - 단, 게시물 작성자가 조회하면 차단 관계인 작성자의 생각(차단 전에 달린 생각)도 포함된다. (작성자가 관리할 수 있도록)
        - 생각 개수는 제공하지 않는다.
        - 첫 페이지(`cursor` 없음)에서는 내가 이 게시물에 남긴 생각을 `myThought`로 함께 제공하고, `items`에서는 제외한다.
            - `myThought`가 `null`: 남긴 생각이 없으므로 입력창을 표시한다.
            - `myThought`가 있음: 입력창 대신 목록 상단에 내 생각을 표시한다.
            - `myThought.isHidden`이 `true`: 신고 누적으로 숨김 처리되어 `content`는 `null`이며, 다시 남길 수 없다.
              입력창 대신 "운영 정책에 따라 숨겨진 생각이 있어 다시 남길 수 없어요."를 표시한다.
        - 다음 페이지(`cursor` 있음)에서는 `myThought`가 항상 `null`이므로, 첫 페이지의 값을 유지한다.
    """.trimIndent()
    request {
        pathParameter<Long>("userKeywordId") {
            description = "조회할 사용자 키워드(게시물) ID"
        }
        queryParameter<Long?>("cursor") {
            description = "페이지네이션에 필요한 커서 값 (초기 호출 시 null 로 요청, 이후 응답의 nextCursor 사용)"
        }
        queryParameter<Int>("size") {
            description = "페이지네이션에 필요한 페이지 크기 (1 ~ 25)"
        }
    }
    response {
        code(HttpStatusCode.OK) {
            body<ThoughtListResponse> {
                description = "생각 목록 (다음 페이지가 없으면 nextCursor는 null)"
                example("ThoughtListResponse") {
                    value = ThoughtListResponse.sample
                }
            }
        }
        code(HttpStatusCode.BadRequest) {
            description = """
                게시물 ID가 0 이하이거나, 커서가 0 이하인 경우 (`${CommonErrorCode.ValidationDefault.code}`),
                게시물 ID 또는 페이지 크기 형식이 잘못되었거나, 페이지 크기가 1 ~ 25 범위를 벗어난 경우 (`${CommonErrorCode.MalformedRequest.code}`)

                - UI 메시지: "요청을 처리할 수 없어요. 잠시 후 다시 시도해 주세요."
            """.trimIndent()
        }
        code(HttpStatusCode.NotFound) {
            description = """
                게시물을 조회할 수 없는 경우 (존재하지 않음, 비활성화, 차단 관계) (`${ThoughtErrorCode.UserKeywordNotFound.code}`)

                - UI 메시지: "삭제되었거나 볼 수 없는 게시물이에요."
            """.trimIndent()
        }
    }
}

private fun RouteConfig.getWrittenThoughtsDocs() {
    summary = "내가 남긴 생각 목록 조회"
    description = """
        내가 다른 사용자의 게시물(사용자 키워드)에 남긴 생각 목록을 최신순으로 조회한다. (커서 기반 페이지네이션)

        - 키워드 명(`keywordName`)은 게시물을 볼 수 없어도 항상 제공한다.
        - `target`이 `null`: 게시물이 삭제되었거나 볼 수 없는 경우다. (숨김, 게시물 작성자 탈퇴, 차단 관계를 구분하지 않는다)
          "삭제되었거나 볼 수 없는 게시물이에요."를 표시하고 게시물로 이동하지 않는다. 생각은 삭제할 수 있다.
        - `isHidden`이 `true`: 신고 누적으로 숨김 처리되어 `content`는 `null`이다.
          "운영 정책에 따라 숨겨진 생각이에요."를 표시하고 게시물로 이동하지 않으며, 삭제할 수 없다.
        - 두 경우에 모두 해당하면 두 문구를 모두 표시한다.
        - 생각 삭제는 생각 삭제 API(`DELETE /thought/{thoughtId}`)를 사용한다.
    """.trimIndent()
    request {
        queryParameter<Long?>("cursor") {
            description = "페이지네이션에 필요한 커서 값 (초기 호출 시 null 로 요청, 이후 응답의 nextCursor 사용)"
        }
        queryParameter<Int>("size") {
            description = "페이지네이션에 필요한 페이지 크기 (1 ~ 25)"
        }
    }
    response {
        code(HttpStatusCode.OK) {
            body<CursorPage<WrittenThoughtResponse, Long>> {
                description = "내가 남긴 생각 목록 (다음 페이지가 없으면 nextCursor는 null)"
                example("CursorPage(WrittenThoughtResponse)") {
                    value = CursorPage(
                        items = listOf(
                            WrittenThoughtResponse.sample.copy(thoughtId = 6),
                            WrittenThoughtResponse.sample.copy(
                                content = null,
                                isHidden = true,
                                target = null,
                            ),
                        ),
                        nextCursor = 5L,
                    )
                }
            }
        }
        code(HttpStatusCode.BadRequest) {
            description = """
                커서가 0 이하인 경우 (`${CommonErrorCode.ValidationDefault.code}`),
                페이지 크기 형식이 잘못되었거나, 페이지 크기가 1 ~ 25 범위를 벗어난 경우 (`${CommonErrorCode.MalformedRequest.code}`)

                - UI 메시지: "요청을 처리할 수 없어요. 잠시 후 다시 시도해 주세요."
            """.trimIndent()
        }
    }
}

private fun RouteConfig.deleteThoughtDocs() {
    summary = "생각 삭제"
    description = """
        생각을 삭제한다. 삭제 후 같은 게시물에 다시 생각을 남길 수 있다.

        - 생각 작성자 본인 또는 생각이 달린 게시물(사용자 키워드)의 작성자만 삭제할 수 있다.
        - 차단 관계여도 차단 전에 달린 생각은 각 사용자가 직접 삭제할 수 있다.
        - 게시물이 삭제되었거나 볼 수 없는 경우에는 생각 작성자만 삭제할 수 있다. (내가 남긴 생각 목록에서 삭제)
        - 신고 누적으로 숨김 처리된 생각은 삭제할 수 없다. (없는 생각으로 처리)
    """.trimIndent()
    request {
        pathParameter<Long>("thoughtId") {
            description = "삭제할 생각 ID"
        }
    }
    response {
        code(HttpStatusCode.NoContent) {
            description = "삭제 성공"
        }
        code(HttpStatusCode.BadRequest) {
            description = """
                생각 ID가 0 이하인 경우 (`${CommonErrorCode.ValidationDefault.code}`),
                생각 ID 형식이 잘못된 경우 (`${CommonErrorCode.MalformedRequest.code}`)

                - UI 메시지: "요청을 처리할 수 없어요. 잠시 후 다시 시도해 주세요."
            """.trimIndent()
        }
        code(HttpStatusCode.NotFound) {
            description = """
                생각이 없거나 신고 누적으로 숨김 처리된 경우 (삭제 도중 숨김 처리된 경우 포함),
                생각 작성자도 게시물 작성자도 아닌 사용자가 삭제하려는 경우 (`${ThoughtErrorCode.ThoughtNotFound.code}`)
                (권한이 없을 때도 404를 반환해 생각의 존재 여부를 드러내지 않는다)

                - UI 메시지: "이미 삭제되었거나 볼 수 없는 생각이에요."
            """.trimIndent()
        }
    }
}
