package com.turnin.domain.thought.infrastructure.provider

import com.turnin.common.model.KeywordName
import com.turnin.common.model.id.UserId
import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.domain.model.ThoughtTarget
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.userKeyword.application.provider.UserKeywordProviderApi

class UserKeywordProviderImpl(private val userKeywordProviderApi: UserKeywordProviderApi) : UserKeywordProvider {
    override suspend fun findThoughtTarget(
        currentUserId: UserId,
        userKeywordId: UserKeywordId,
    ): ThoughtTarget? =
        userKeywordProviderApi.findDetail(currentUserId, userKeywordId)?.let { detail ->
            ThoughtTarget(
                ownerId = UserId(detail.userInfo.userId),
                keywordName = KeywordName(detail.keywordName),
                thoughtEnabled = detail.thoughtEnabled,
            )
        }
}
