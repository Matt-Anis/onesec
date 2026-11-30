package com.mattanis.onesec.service

import android.content.Context
import android.content.Intent
import com.mattanis.onesec.core.model.LimitGroup

object BlockContract {
    const val ACTION_BLOCKED: String = "com.mattanis.onesec.action.BLOCKED"
    const val EXTRA_GROUP_ID: String = "extra_group_id"
    const val EXTRA_GROUP_NAME: String = "extra_group_name"
    const val EXTRA_TARGET_PACKAGE: String = "extra_target_package"
    const val EXTRA_SCOPE: String = "extra_scope"
    const val EXTRA_PERIOD: String = "extra_period"
    const val EXTRA_USED_MS: String = "extra_used_ms"
    const val EXTRA_LIMIT_MS: String = "extra_limit_ms"
    const val EXTRA_RESETS_AT_MS: String = "extra_resets_at_ms"

    fun createBlockedIntent(
        context: Context,
        group: LimitGroup,
        targetPackage: String,
        usedMs: Long,
        limitMs: Long,
        resetsAtMs: Long,
    ): Intent = Intent(ACTION_BLOCKED).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_GROUP_ID, group.id)
        putExtra(EXTRA_GROUP_NAME, group.name)
        putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
        putExtra(EXTRA_SCOPE, group.scope.name)
        putExtra(EXTRA_PERIOD, group.period.name)
        putExtra(EXTRA_USED_MS, usedMs)
        putExtra(EXTRA_LIMIT_MS, limitMs)
        putExtra(EXTRA_RESETS_AT_MS, resetsAtMs)
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                Intent.FLAG_ACTIVITY_NO_ANIMATION,
        )
    }
}
