package com.turnin.common.plugin

import com.turnin.common.route.Api
import com.turnin.common.util.config.AppConfig
import com.turnin.common.util.config.RunEnvironment
import com.turnin.common.util.config.RunEnvironment.Companion.toRunEnvironment
import com.turnin.common.util.healthRoutes
import com.turnin.domain.account.application.AccountUseCases
import com.turnin.domain.account.presentation.accountRoutes
import com.turnin.domain.announcement.application.usecase.AnnouncementAdminUseCases
import com.turnin.domain.announcement.application.usecase.AnnouncementUseCases
import com.turnin.domain.announcement.presentation.route.announcementAdminRoutes
import com.turnin.domain.announcement.presentation.route.announcementRoutes
import com.turnin.domain.auth.application.usecase.AuthAdminUseCases
import com.turnin.domain.auth.application.usecase.AuthUseCases
import com.turnin.domain.auth.presentation.route.authAdminRoutes
import com.turnin.domain.auth.presentation.route.authRoutes
import com.turnin.domain.block.application.usecase.BlockUseCases
import com.turnin.domain.block.presentation.route.blockRoutes
import com.turnin.domain.contentReport.application.usecase.ContentReportUseCases
import com.turnin.domain.contentReport.presentation.route.contentReportRoutes
import com.turnin.domain.discover.application.usecase.DiscoverUseCases
import com.turnin.domain.discover.presentation.route.discoverRoutes
import com.turnin.domain.feed.application.usecase.FeedUseCases
import com.turnin.domain.feed.presentation.route.feedRoutes
import com.turnin.domain.file.application.usecase.FileUseCases
import com.turnin.domain.file.presentation.route.fileRoutes
import com.turnin.domain.friend.application.usecase.FriendUseCases
import com.turnin.domain.friend.presentation.route.friendRoutes
import com.turnin.domain.keyword.application.usecase.KeywordUseCases
import com.turnin.domain.keyword.presentation.route.keywordRoutes
import com.turnin.domain.notification.application.usecase.NotificationUseCases
import com.turnin.domain.notification.presentation.route.notificationRoutes
import com.turnin.domain.pingPong.application.usecase.PingPongUseCases
import com.turnin.domain.pingPong.presentation.route.pingPongRoutes
import com.turnin.domain.report.application.usecase.ReportUseCases
import com.turnin.domain.report.presentation.route.reportRoutes
import com.turnin.domain.thought.application.usecase.ThoughtUseCases
import com.turnin.domain.thought.presentation.route.thoughtRoutes
import com.turnin.domain.user.application.usecase.UserUseCases
import com.turnin.domain.user.presentation.route.userRoutes
import com.turnin.domain.userKeyword.application.usecase.UserKeywordUseCases
import com.turnin.domain.userKeyword.presentation.route.externalUserKeywordRoutes
import com.turnin.domain.userKeyword.presentation.route.userKeywordRoutes
import io.github.smiley4.ktoropenapi.openApi
import io.github.smiley4.ktoropenapi.route
import io.github.smiley4.ktorswaggerui.swaggerUI
import io.ktor.server.application.Application
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.routing.Route
import io.ktor.server.routing.routing
import kotlin.getValue
import org.koin.ktor.ext.get
import org.koin.ktor.ext.inject

fun Application.configureRouting() {
    val appConfig = get<AppConfig>()
    val environment = appConfig.getOrDefault("ktor.environment", "")

    val accountUseCases by inject<AccountUseCases>()
    val authUseCases by inject<AuthUseCases>()
    val authAdminUseCases by inject<AuthAdminUseCases>()
    val userUseCases by inject<UserUseCases>()
    val fileUseCases by inject<FileUseCases>()
    val keywordUseCases by inject<KeywordUseCases>()
    val userKeywordUseCases by inject<UserKeywordUseCases>()
    val pingPongUseCases by inject<PingPongUseCases>()
    val thoughtUseCases by inject<ThoughtUseCases>()
    val reportUseCases by inject<ReportUseCases>()
    val contentReportUseCases by inject<ContentReportUseCases>()
    val friendUseCases by inject<FriendUseCases>()
    val discoverUseCases by inject<DiscoverUseCases>()
    val feedUseCases by inject<FeedUseCases>()
    val blockUseCases by inject<BlockUseCases>()
    val notificationUseCases by inject<NotificationUseCases>()
    val announcementUseCases by inject<AnnouncementUseCases>()
    val announcementAdminUseCases by inject<AnnouncementAdminUseCases>()

    routing {
        customRoutingOption(environment.toRunEnvironment())

        // Add Turnin routes
        route(Api.ROUTE, { description = "Turnin API" }) {
            // 헬스 체크 라우트
            healthRoutes(route = Api.Health)

            // 일반 사용자 라우트
            route(Api.V1.ROUTE, { description = "Turnin API V1" }) {
                authRoutes(route = Api.V1.Auth, usecase = authUseCases)
                fileRoutes(route = Api.V1.File, usecase = fileUseCases)
                authenticatedUserRoute {
                    rateLimit(RateLimitToken.AUTHENTICATED_DEFAULT.ktorName) {
                        accountRoutes(route = Api.V1.Account, usecase = accountUseCases)
                        userRoutes(route = Api.V1.User, usecase = userUseCases)
                        keywordRoutes(route = Api.V1.Keyword, usecase = keywordUseCases)
                        userKeywordRoutes(route = Api.V1.UserKeyword, usecase = userKeywordUseCases)
                        pingPongRoutes(route = Api.V1.PingPong, usecase = pingPongUseCases)
                        thoughtRoutes(route = Api.V1.Thought, usecase = thoughtUseCases)
                        reportRoutes(route = Api.V1.Report, usecase = reportUseCases)
                        contentReportRoutes(route = Api.V1.ContentReport, usecase = contentReportUseCases)
                        friendRoutes(route = Api.V1.Friend, usecase = friendUseCases)
                        discoverRoutes(route = Api.V1.Discover, usecase = discoverUseCases)
                        feedRoutes(route = Api.V1.Feed, usecase = feedUseCases)
                        blockRoutes(route = Api.V1.Block, usecase = blockUseCases)
                        notificationRoutes(route = Api.V1.Notification, usecase = notificationUseCases)
                        announcementRoutes(route = Api.V1.Announcement, usecase = announcementUseCases)

                        // 도메인과 API 명세서에 표시되는 위치가 다른 라우트
                        externalUserKeywordRoutes(route = Api.V1.User, usecase = userKeywordUseCases)
                    }
                }
            }

            // 관리자 라우트
            route(Api.Admin.ROUTE, { description = "Admin API" }) {
                rateLimit(RateLimitToken.ADMIN.ktorName) {
                    authAdminRoutes(route = Api.Admin.Auth, usecase = authAdminUseCases)
                }
                authenticatedAdminRoute {
                    rateLimit(RateLimitToken.ADMIN.ktorName) {
                        announcementAdminRoutes(route = Api.Admin.Announcement, usecase = announcementAdminUseCases)
                    }
                }
            }
        }
    }
}

private fun Route.customRoutingOption(runEnvironment: RunEnvironment) {
    if (runEnvironment != RunEnvironment.Prod) {
        // 일반 API 문서
        route("api.json") { openApi() }
        route("swagger") { swaggerUI("/api.json") }

        // 관리자 API 문서
        route("admin-api.json") { openApi("admin") }
        route("swagger/admin") { swaggerUI("/admin-api.json") }
    }
}
