package com.turnin.domain.thought.exception

import com.turnin.common.exception.ApiErrorCode

/**
 * 생각 커스텀 에러 코드
 */
sealed class ThoughtErrorCode(
    raw: String,
    description: String,
) : ApiErrorCode(raw, description) {
    /** 생각을 남길 게시물(사용자 키워드)을 찾을 수 없는 경우 */
    data object UserKeywordNotFound : ThoughtErrorCode(TH001, "게시물을 찾을 수 없습니다.")

    /** 본인 게시물에 생각을 남기려는 경우 */
    data object CannotWriteOnOwnUserKeyword : ThoughtErrorCode(TH002, "본인 게시물에는 생각을 남길 수 없습니다.")

    /** 생각 받기가 꺼진 게시물에 생각을 남기려는 경우 */
    data object ThoughtDisabled : ThoughtErrorCode(TH003, "생각을 받지 않는 게시물입니다.")

    /** 이미 생각을 남긴 게시물에 다시 남기려는 경우 */
    data object AlreadyWritten : ThoughtErrorCode(TH004, "이미 생각을 남긴 게시물입니다.")

    /** 신고 누적으로 숨김 처리된 생각이 있는 게시물에 다시 남기려는 경우 */
    data object HiddenThoughtExists : ThoughtErrorCode(TH005, "숨김 처리된 생각이 있어 다시 남길 수 없습니다.")

    /** 생각이 없거나 신고 누적으로 숨김 처리된 경우 */
    data object ThoughtNotFound : ThoughtErrorCode(TH006, "생각을 찾을 수 없습니다.")

    /** 생각 작성자도 게시물 작성자도 아닌 사용자가 생각을 삭제하려는 경우 */
    data object NoPermissionToDelete : ThoughtErrorCode(TH007, "삭제할 권한이 없습니다.")
}

private const val TH001 = "TH001"
private const val TH002 = "TH002"
private const val TH003 = "TH003"
private const val TH004 = "TH004"
private const val TH005 = "TH005"
private const val TH006 = "TH006"
private const val TH007 = "TH007"
