package com.turnin.domain.thought.application.usecase

data class ThoughtUseCases(
    /** @see CreateThoughtUseCase */
    val create: CreateThoughtUseCase,
    /** @see GetThoughtsUseCase */
    val getThoughts: GetThoughtsUseCase,
    /** @see DeleteThoughtUseCase */
    val delete: DeleteThoughtUseCase,
    /** @see GetWrittenThoughtsUseCase */
    val getWrittenThoughts: GetWrittenThoughtsUseCase,
)
