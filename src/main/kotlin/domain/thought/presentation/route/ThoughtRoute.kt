package com.turnin.domain.thought.presentation.route

import com.turnin.common.exception.common.CommonErrorCode
import com.turnin.common.plugin.AuthenticatedRoute
import com.turnin.common.route.Api
import com.turnin.common.validator.inputValidationAndReturn
import com.turnin.domain.thought.application.usecase.ThoughtUseCases
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.exception.ThoughtErrorCode
import com.turnin.domain.thought.presentation.dto.CreateThoughtRequest
import com.turnin.domain.thought.presentation.dto.ThoughtResponse
import com.turnin.domain.thought.presentation.dto.toResponse
import io.github.smiley4.ktoropenapi.config.RouteConfig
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
