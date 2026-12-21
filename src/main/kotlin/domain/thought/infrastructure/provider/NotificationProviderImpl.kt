package com.turnin.domain.thought.infrastructure.provider

import com.turnin.domain.notification.application.provider.NotificationProviderApi
import com.turnin.domain.thought.domain.model.ThoughtNotificationCommand
import com.turnin.domain.thought.domain.provider.NotificationProvider

class NotificationProviderImpl(private val notificationProviderApi: NotificationProviderApi) : NotificationProvider {
    override suspend fun sendNotification(command: ThoughtNotificationCommand) {
        notificationProviderApi.sendNotification(
            receiverId = command.receiverId,
            notiType = command.notiType,
            title = command.title,
            message = command.message,
            refId = command.refId,
            refType = command.refType,
            refData = command.refData,
        )
    }
}
