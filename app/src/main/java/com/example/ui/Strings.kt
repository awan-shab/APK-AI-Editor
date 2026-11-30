package com.example.ui

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

enum class AppLanguage {
    ENGLISH, URDU
}

enum class AppThemeMode {
    DARK, LIGHT
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun appString(@StringRes id: Int, appLanguage: AppLanguage = LocalAppLanguage.current): String {
    val context = LocalContext.current
    val locale = if (appLanguage == AppLanguage.URDU) Locale("ur") else Locale("en")
    return remember(id, locale, context) {
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config).resources.getString(id)
    }
}

@Composable
fun appStringFormat(
    @StringRes id: Int,
    vararg formatArgs: Any,
    appLanguage: AppLanguage = LocalAppLanguage.current
): String {
    val context = LocalContext.current
    val locale = if (appLanguage == AppLanguage.URDU) Locale("ur") else Locale("en")
    return remember(id, locale, context, *formatArgs) {
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config).resources.getString(id, *formatArgs)
    }
}

object AppStrings {
    fun getRes(
        @StringRes id: Int,
        context: Context,
        lang: AppLanguage,
        vararg formatArgs: Any
    ): String {
        val locale = if (lang == AppLanguage.URDU) Locale("ur") else Locale("en")
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        val res = context.createConfigurationContext(config).resources
        return if (formatArgs.isEmpty()) res.getString(id) else res.getString(id, *formatArgs)
    }
}
