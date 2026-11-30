/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.discord

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.metrolist.android.BuildConfig
import com.metrolist.android.MainActivity

internal object DiscordSocialSdkRuntime {
    /** The AAR's only Java integration hook; absence is expected in SDK-free builds. */
    private fun setEngineActivity(activity: Activity) {
        if (!BuildConfig.DISCORD_SOCIAL_SDK_AVAILABLE) return
        runCatching {
            Class
                .forName("com.discord.socialsdk.DiscordSocialSdkInit")
                .getMethod("setEngineActivity", Activity::class.java)
                .invoke(null, activity)
        }
    }

    /** Registers the engine activity before the launcher renders; a no-op in SDK-free builds. */
    fun register(application: Application) {
        if (!BuildConfig.DISCORD_SOCIAL_SDK_AVAILABLE) return
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) {
                    if (activity is MainActivity) setEngineActivity(activity)
                }

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityResumed(activity: Activity) = Unit

                override fun onActivityPaused(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }
}
