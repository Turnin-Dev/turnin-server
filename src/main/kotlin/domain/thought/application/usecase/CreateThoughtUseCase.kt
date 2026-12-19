package com.turnin.domain.thought.application.usecase

import com.turnin.common.db.DatabaseException
import com.turnin.common.firebase.RefDataKey
import com.turnin.common.firebase.RefType
import com.turnin.common.model.NotificationType
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.common.util.log.AppLoggerFactory
import com.turnin.common.validator.ValidatorException
import com.turnin.domain.thought.application.dto.ThoughtDto
import com.turnin.domain.thought.application.dto.toDto
import com.turnin.domain.thought.domain.message.ThoughtNotificationMessage
import com.turnin.domain.thought.domain.model.ThoughtContent
import com.turnin.domain.thought.domain.model.ThoughtNotificationCommand
import com.turnin.domain.thought.domain.provider.NotificationProvider
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.thought.domain.provider.UserProvider
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.exception.ThoughtException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 생각 작성
 *
 * 다른 사용자의 게시물(사용자 키워드)에 생각을 남긴다. 동일 게시물에는 1개만 남길 수 있다. (삭제 후 재작성 가능)
 *
 * 생각 등록 후 게시물 작성자에게 알림을 비동기로 전송한다. (알림 전송 실패 시에도 생각 등록은 성공으로 처리)
 *
 * @throws [ValidatorException] 앞뒤 공백을 제거한 내용이 비어있거나 최대 글자 수를 초과한 경우
 * @throws [ThoughtException.UserKeywordNotFound] 게시물이 없거나, 비활성화/차단 관계로 조회할 수 없는 경우
 * @throws [ThoughtException.CannotWriteOnOwnUserKeyword] 본인 게시물에 생각을 남기려는 경우
 * @throws [ThoughtException.ThoughtDisabled] 생각 받기가 꺼진 게시물인 경우
 * @throws [ThoughtException.AlreadyWritten] 이미 생각을 남긴 게시물인 경우
 * @throws [ThoughtException.HiddenThoughtExists] 남긴 생각이 신고 누적으로 숨김 처리된 게시물인 경우 (재작성 불가)
 */
class CreateThoughtUseCase(
    private val thoughtRepository: ThoughtRepository,
    private val userKeywordProvider: UserKeywordProvider,
    private val userProvider: UserProvider,
    private val notificationProvider: NotificationProvider,
    private val applicationScope: CoroutineScope,
) {
    /**
     * @param authorId 생각 작성자(요청자) ID
     * @param userKeywordId 생각을 남길 사용자 키워드(게시물) ID
     * @param content 생각 내용
     *
     * @return 생성된 [ThoughtDto]
     */
    suspend operator fun invoke(
        authorId: UserId,
        userKeywordId: Long,
        content: String,
    ): ThoughtDto {
        val userKeywordIdVO = UserKeywordId(userKeywordId)
        val contentVO = ThoughtContent(content)

        val target = userKeywordProvider.findThoughtTarget(authorId, userKeywordIdVO)
            ?: throw ThoughtException.UserKeywordNotFound()
        if (target.ownerId == authorId) {
            throw ThoughtException.CannotWriteOnOwnUserKeyword()
        }
        if (!target.thoughtEnabled) {
            throw ThoughtException.ThoughtDisabled()
        }

        // 게시물당 1인 1개는 DB 유니크 제약으로 보장한다. (동시 요청에도 안전)
        val thought = try {
            thoughtRepository.create(userKeywordIdVO, authorId, contentVO)
        } catch (e: DatabaseException.DuplicatedDataException) {
            // 안내 문구를 구분하기 위해, 중복인 경우에만 숨김 여부를 추가로 조회한다.
            if (thoughtRepository.existsHidden(userKeywordIdVO, authorId)) {
                throw ThoughtException.HiddenThoughtExists(e)
            }
            throw ThoughtException.AlreadyWritten(e)
        }

        // 게시물 작성자에게 생각 알림 전송 (비동기 - 사용자 응답과 무관)
        applicationScope.launch {
            runCatching {
                val authorName = userProvider.findUserName(authorId)
                    ?: return@launch
                notificationProvider.sendNotification(
                    ThoughtNotificationCommand(
                        receiverId = target.ownerId,
                        notiType = NotificationType.THOUGHT,
                        title = ThoughtNotificationMessage.TITLE,
                        message = ThoughtNotificationMessage.message(authorName.value, target.keywordName.value),
                        refId = userKeywordIdVO.value,
                        refType = RefType.KEYWORD,
                        refData = mapOf(RefDataKey.REF_OWNER_ID to target.ownerId.value.toString()),
                    ),
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                LOGGER.warn("생각 알림 전송 실패 | thoughtId=${thought.id.value}", e)
            }
        }

        return thought.toDto()
    }
}

private val LOGGER = AppLoggerFactory.createLogger<CreateThoughtUseCase>()
