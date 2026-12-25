package com.turnin.domain.thought.exception

import com.turnin.common.exception.ApiErrorCode
import com.turnin.common.exception.ApiException
import io.ktor.http.HttpStatusCode

/**
 * 생각 커스텀 예외
 */
sealed class ThoughtException(
    code: ApiErrorCode,
    status: HttpStatusCode,
    message: String = code.description,
    cause: Throwable? = null,
) : ApiException(code, status, message, cause) {
    /** 게시물이 없거나, 비활성화/차단 관계로 조회할 수 없는 경우 */
    class UserKeywordNotFound :
        ThoughtException(
            code = ThoughtErrorCode.UserKeywordNotFound,
            status = HttpStatusCode.NotFound,
        )

    /** 본인 게시물에 생각을 남기려는 경우 */
    class CannotWriteOnOwnUserKeyword :
        ThoughtException(
            code = ThoughtErrorCode.CannotWriteOnOwnUserKeyword,
            status = HttpStatusCode.BadRequest,
        )

    /** 생각 받기가 꺼진 게시물에 생각을 남기려는 경우 */
    class ThoughtDisabled :
        ThoughtException(
            code = ThoughtErrorCode.ThoughtDisabled,
            status = HttpStatusCode.Forbidden,
        )

    /** 이미 생각을 남긴 게시물에 다시 남기려는 경우 */
    class AlreadyWritten(cause: Throwable? = null) :
        ThoughtException(
            code = ThoughtErrorCode.AlreadyWritten,
            status = HttpStatusCode.Conflict,
            cause = cause,
        )

    /** 신고 누적으로 숨김 처리된 생각이 있는 게시물에 다시 남기려는 경우 */
    class HiddenThoughtExists(cause: Throwable? = null) :
        ThoughtException(
            code = ThoughtErrorCode.HiddenThoughtExists,
            status = HttpStatusCode.Conflict,
            cause = cause,
        )

    /** 생각이 없거나 신고 누적으로 숨김 처리된 경우, 또는 삭제 권한이 없는 경우 */
    class ThoughtNotFound(message: String = ThoughtErrorCode.ThoughtNotFound.description) :
        ThoughtException(
            code = ThoughtErrorCode.ThoughtNotFound,
            status = HttpStatusCode.NotFound,
            message = message,
        )
}
