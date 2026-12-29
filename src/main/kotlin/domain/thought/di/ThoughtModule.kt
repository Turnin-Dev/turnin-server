package com.turnin.domain.thought.di

import com.turnin.common.di.IOApplicationScopeQualifier
import com.turnin.domain.thought.application.provider.ThoughtContentReportApi
import com.turnin.domain.thought.application.provider.ThoughtDeletionSupportApi
import com.turnin.domain.thought.application.usecase.CreateThoughtUseCase
import com.turnin.domain.thought.application.usecase.DeleteThoughtUseCase
import com.turnin.domain.thought.application.usecase.GetThoughtsUseCase
import com.turnin.domain.thought.application.usecase.GetWrittenThoughtsUseCase
import com.turnin.domain.thought.application.usecase.ThoughtUseCases
import com.turnin.domain.thought.domain.provider.NotificationProvider
import com.turnin.domain.thought.domain.provider.UserKeywordProvider
import com.turnin.domain.thought.domain.provider.UserProvider
import com.turnin.domain.thought.domain.repository.ThoughtRepository
import com.turnin.domain.thought.infrastructure.provider.NotificationProviderImpl
import com.turnin.domain.thought.infrastructure.provider.UserKeywordProviderImpl
import com.turnin.domain.thought.infrastructure.provider.UserProviderImpl
import com.turnin.domain.thought.infrastructure.repository.ThoughtRepositoryImpl
import org.koin.dsl.module

val thoughtModule = module {
    // Repository
    single<ThoughtRepository> { ThoughtRepositoryImpl() }

    // Provider
    single<UserKeywordProvider> { UserKeywordProviderImpl(get()) }
    single<UserProvider> { UserProviderImpl(get()) }
    single<NotificationProvider> { NotificationProviderImpl(get()) }
    single { ThoughtDeletionSupportApi(get()) }
    single { ThoughtContentReportApi(get()) }

    // UseCases
    single { CreateThoughtUseCase(get(), get(), get(), get(), get(IOApplicationScopeQualifier)) }
    single { GetThoughtsUseCase(get(), get()) }
    single { DeleteThoughtUseCase(get()) }
    single { GetWrittenThoughtsUseCase(get()) }
    single { ThoughtUseCases(get(), get(), get(), get()) }
}
