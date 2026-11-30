package com.mattanis.onesec.service

import android.content.Context
import android.content.Intent

object InterceptionContract {
    const val ACTION_INTERCEPT: String = "com.mattanis.onesec.action.INTERCEPT"
    const val EXTRA_TARGET_PACKAGE: String = "extra_target_package"
    const val EXTRA_DELAY_SECONDS: String = "extra_delay_seconds"
    const val EXTRA_IS_PREVIEW: String = "extra_is_preview"

    fun createInterceptIntent(
        context: Context,
        targetPackage: String,
        delaySeconds: Int,
        isPreview: Boolean = false,
    ): Intent = Intent(ACTION_INTERCEPT).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
        putExtra(EXTRA_DELAY_SECONDS, delaySeconds)
        putExtra(EXTRA_IS_PREVIEW, isPreview)
        addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                Intent.FLAG_ACTIVITY_NO_ANIMATION,
        )
    }
}
