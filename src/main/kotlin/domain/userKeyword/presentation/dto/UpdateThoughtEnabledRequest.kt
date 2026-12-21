package com.turnin.domain.userKeyword.presentation.dto

import kotlinx.serialization.Serializable

/**
 * 생각 받기 설정 변경 요청 바디
 *
 * @property thoughtEnabled 생각 받기 여부
 */
@Serializable
data class UpdateThoughtEnabledRequest(
    val thoughtEnabled: Boolean,
) {
    companion object {
        val sample = UpdateThoughtEnabledRequest(thoughtEnabled = false)
    }
}
