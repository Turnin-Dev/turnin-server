package com.turnin.domain.account.application

import com.turnin.common.db.suspendTransaction
import com.turnin.common.model.id.UserId
import com.turnin.common.util.log.AppLoggerFactory
import com.turnin.common.util.log.LogAction
import com.turnin.common.util.log.LogTag
import com.turnin.common.util.log.LogType
import com.turnin.domain.account.exception.AccountException
import com.turnin.domain.announcement.application.provider.AnnouncementDeletionSupportApi
import com.turnin.domain.auth.application.provider.AuthDeletionSupportApi
import com.turnin.domain.block.application.provider.BlockDeletionSupportApi
import com.turnin.domain.file.application.provider.FileDeletionSupportApi
import com.turnin.domain.friend.application.provider.FriendDeletionSupportApi
import com.turnin.domain.notification.application.provider.NotificationDeletionSupportApi
import com.turnin.domain.pingPong.application.provider.PingPongDeletionSupportApi
import com.turnin.domain.thought.application.provider.ThoughtDeletionSupportApi
import com.turnin.domain.user.application.provider.UserDeletionSupportApi
import com.turnin.domain.userKeyword.application.provider.UserKeywordDeletionSupportApi

/**
 * 계정 삭제
 *
 * @see invoke
 */
class DeleteAccountUseCase(
    private val authDeletionSupportApi: AuthDeletionSupportApi,
    private val userDeletionSupportApi: UserDeletionSupportApi,
    private val friendDeletionSupportApi: FriendDeletionSupportApi,
    private val blockDeletionSupportApi: BlockDeletionSupportApi,
    private val userKeywordDeletionSupportApi: UserKeywordDeletionSupportApi,
    private val fileDeletionSupportApi: FileDeletionSupportApi,
    private val notificationDeletionSupportApi: NotificationDeletionSupportApi,
    private val pingPongDeletionSupportApi: PingPongDeletionSupportApi,
    private val thoughtDeletionSupportApi: ThoughtDeletionSupportApi,
    private val announcementDeletionSupportApi: AnnouncementDeletionSupportApi,
) {
    /**
     * 계정을 삭제한다.
     *
     * 자세한 내용은 기능 명세서 **`RQ-3`** 참고
     *
     * @param userId 사용자 ID
     *
     * @throws AccountException.UserNotFound 사용자가 존재하지 않는 경우 예외가 발생한다.
     */
    suspend operator fun invoke(userId: Long) {
        LOGGER.info(
            message = "Account deletion attempt: userId=$userId",
            tags = mapOf(
                LogTag.LOG_TYPE.key to LogType.PRIVACY.value,
                LogTag.ACTION.key to LogAction.WITHDRAWAL_ATTEMPT.value,
                LogTag.USER_ID.key to userId.toString(),
            ),
        )

        val profileImageUrl = suspendTransaction {
            val userIDVO = UserId(userId)
            val user = userDeletionSupportApi.findById(userIDVO)
                ?: throw AccountException.UserNotFound()

            // 1. 사용자 데이터 삭제/비식별화
            // - 피드/탐색 조회 쿼리 때문에 삭제 시 트랜잭션 내부에서 정확한 순서대로 삭제해야 한다.
            authDeletionSupportApi.deleteRefreshToken(userIDVO)
            notificationDeletionSupportApi.deleteAll(userIDVO)
            announcementDeletionSupportApi.deleteReadsByUserId(userIDVO)
            friendDeletionSupportApi.deleteAll(userIDVO)
            blockDeletionSupportApi.deleteAll(userIDVO)
            // 핑퐁은 신고 여부와 관계없이 즉시 삭제한다. (신고된 핑퐁은 content_report 스냅샷으로 보관된다)
            pingPongDeletionSupportApi.deleteAllByUserId(userIDVO)
            // 게시물은 신고 데이터와의 연계에 필요한 것(신고된 게시물)만 Soft Delete 하여 남기고, 나머지는 삭제한다.
            // TODO: 사용자, 키워드 비활성화 시 필요없는 부분은 전부 null혹은 빈 문자열로 바꾸는 것을 고려해야 함.
            userKeywordDeletionSupportApi.deleteUnreportedByUserId(userIDVO)
            userKeywordDeletionSupportApi.softDeleteAll(userIDVO)
            userDeletionSupportApi.anonymizeProviderId(userIDVO, user.providerId)
            userDeletionSupportApi.deactivate(userIDVO)
            // 사용자 행이 남아 CASCADE가 실행되지 않으므로, 사용자가 남긴 생각을 명시적으로 삭제한다.
            // 사용자의 게시물에 다른 사용자가 남긴 생각은 생각 작성자의 글이므로 보존한다. (게시물이 파기되면 연결만 끊긴다)
            // 동시에 작성 중이던 생각까지 삭제하기 위해 반드시 사용자를 비활성화한 뒤에 삭제한다.
            thoughtDeletionSupportApi.deleteAllByAuthorId(userIDVO)

            // 트랜잭션 외부에서 필요한 데이터 반환
            user.profileImageUrl
        }

        LOGGER.info(
            message = "Account deletion successful: userId=$userId",
            tags = mapOf(
                LogTag.LOG_TYPE.key to LogType.PRIVACY.value,
                LogTag.ACTION.key to LogAction.WITHDRAWAL_SUCCESS.value,
                LogTag.USER_ID.key to userId.toString(),
            ),
        )

        // 2. 파일 서버 정리 (스토리지 서버에 있는 사용자의 데이터를 모두 삭제)
        profileImageUrl?.let {
            try {
                fileDeletionSupportApi.deleteFile(it)
            } catch (e: Exception) {
                LOGGER.warn(
                    message = "Failed to delete profile image during account deletion.",
                    tags = mapOf(
                        LogTag.LOG_TYPE.key to LogType.NORMAL.value,
                        LogTag.ACTION.key to LogAction.FILE_DELETE_FAILURE.value,
                        LogTag.USER_ID.key to userId.toString(),
                    ),
                    e = e,
                )
            }
        }
    }
}

private val LOGGER = AppLoggerFactory.createLogger<DeleteAccountUseCase>()
