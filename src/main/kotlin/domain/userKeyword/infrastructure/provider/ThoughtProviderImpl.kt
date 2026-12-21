package com.turnin.domain.userKeyword.infrastructure.provider

import com.turnin.common.model.id.UserKeywordId
import com.turnin.domain.thought.application.provider.ThoughtDeletionSupportApi
import com.turnin.domain.userKeyword.domain.provider.ThoughtProvider

class ThoughtProviderImpl(private val thoughtDeletionSupportApi: ThoughtDeletionSupportApi) : ThoughtProvider {
    override suspend fun deleteAllByUserKeywordId(userKeywordId: UserKeywordId) =
        thoughtDeletionSupportApi.deleteAllByUserKeywordId(userKeywordId)
}
