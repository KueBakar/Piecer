package com.piecer.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import com.piecer.app.BuildConfig
import com.piecer.app.R
import com.piecer.app.util.BreadcrumbLog

enum class PiecerTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home(
        route = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    Transactions(
        route = "transactions",
        labelRes = R.string.nav_transactions,
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    Statistics(
        route = "statistics",
        labelRes = R.string.nav_statistics,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    ),
    More(
        route = "more",
        labelRes = R.string.nav_more,
        selectedIcon = Icons.Rounded.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz
    )
}

object PiecerRoutes {
    const val ADD_TRANSACTION = "add_transaction"
    const val TRANSACTION_SUCCESS = "transaction_success"
    const val WALLETS = "wallets"
    const val BUDGETS = "budgets"
    const val GOALS = "goals"
    const val PIECES = "pieces"
    const val RECURRING = "recurring"
    const val CATEGORIES = "categories"
    const val DEBTS = "debts"
    const val SPLIT_BILL = "split_bill"
    const val NET_WORTH = "net_worth"
    const val SETTINGS = "settings"
    const val REMINDER_SETTINGS = "reminder_settings"
    const val REMINDER_STATUS = "reminder_status"
    const val ABOUT = "about"
    const val CRASH_REPORT = "crash_report"
    const val WRAPPED = "wrapped"
}

/**
 * Satu sumber kebenaran untuk daftar rute yang terdaftar di NavHost.
 */
object PiecerDestinations {
    val fullScreenRoutes: Set<String> = setOf(
        PiecerRoutes.ADD_TRANSACTION,
        PiecerRoutes.TRANSACTION_SUCCESS,
        PiecerRoutes.WALLETS,
        PiecerRoutes.BUDGETS,
        PiecerRoutes.GOALS,
        PiecerRoutes.PIECES,
        PiecerRoutes.RECURRING,
        PiecerRoutes.CATEGORIES,
        PiecerRoutes.DEBTS,
        PiecerRoutes.SPLIT_BILL,
        PiecerRoutes.NET_WORTH,
        PiecerRoutes.SETTINGS,
        PiecerRoutes.REMINDER_SETTINGS,
        PiecerRoutes.REMINDER_STATUS,
        PiecerRoutes.ABOUT,
        PiecerRoutes.CRASH_REPORT,
        PiecerRoutes.WRAPPED
    )

    val alwaysRegisteredRoutes: Set<String> =
        PiecerTab.entries.map { it.route }.toSet() + (fullScreenRoutes - PiecerRoutes.CRASH_REPORT)

    fun registeredRoutes(
        crashDiagnosticsEnabled: Boolean = BuildConfig.CRASH_DIAGNOSTICS_ENABLED
    ): Set<String> {
        return if (crashDiagnosticsEnabled) {
            alwaysRegisteredRoutes + PiecerRoutes.CRASH_REPORT
        } else {
            alwaysRegisteredRoutes
        }
    }

    fun isRegistered(
        route: String,
        crashDiagnosticsEnabled: Boolean = BuildConfig.CRASH_DIAGNOSTICS_ENABLED
    ): Boolean = route in registeredRoutes(crashDiagnosticsEnabled)
}

/**
 * Menavigasi ke [route] secara aman; menangkap [IllegalArgumentException] bila rute
 * tidak ada di NavHost, mencatat ke [BreadcrumbLog], dan memanggil [onUnavailable].
 */
fun NavHostController.safeNavigate(
    route: String,
    onUnavailable: (String) -> Unit,
    builder: (NavOptionsBuilder.() -> Unit)? = null
): Boolean {
    return try {
        if (builder != null) {
            navigate(route, builder)
        } else {
            navigate(route)
        }
        true
    } catch (e: IllegalArgumentException) {
        BreadcrumbLog.record(
            category = "NAV",
            message = "safeNavigate failed route=$route error=${e.message}",
            syncWrite = true
        )
        onUnavailable(route)
        false
    }
}
