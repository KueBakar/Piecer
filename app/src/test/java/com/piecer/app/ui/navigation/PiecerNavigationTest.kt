package com.piecer.app.ui.navigation

import com.piecer.app.ui.screens.more.MoreTileCatalog
import com.piecer.app.ui.screens.more.MoreTileDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PiecerNavigationTest {

    @Test
    fun `every more tile destination is registered in release and debug graphs or has valid overlay`() {
        val releaseRoutes = PiecerDestinations.registeredRoutes(crashDiagnosticsEnabled = false)
        val debugRoutes = PiecerDestinations.registeredRoutes(crashDiagnosticsEnabled = true)

        assertEquals(12, MoreTileCatalog.allTiles.size)
        assertEquals(12, MoreTileCatalog.allTiles.map { it.id }.toSet().size)

        MoreTileCatalog.allTiles.forEach { tile ->
            when (val dest = tile.destination) {
                is MoreTileDestination.Route -> {
                    assertTrue(
                        "Tile '${tile.id}' route '${dest.route}' tidak terdaftar di release NavHost",
                        dest.route in releaseRoutes
                    )
                    assertTrue(
                        "Tile '${tile.id}' route '${dest.route}' tidak terdaftar di debug NavHost",
                        dest.route in debugRoutes
                    )
                }
                is MoreTileDestination.Overlay -> {
                    assertTrue(
                        "Tile '${tile.id}' memiliki jenis overlay tidak valid: ${dest.type}",
                        dest.isValid()
                    )
                }
            }
        }
    }

    @Test
    fun `wrapped and shortcut routes are registered even when crash diagnostics disabled`() {
        val releaseRoutes = PiecerDestinations.registeredRoutes(crashDiagnosticsEnabled = false)
        assertTrue(PiecerRoutes.WRAPPED in releaseRoutes)
        assertTrue(PiecerRoutes.ADD_TRANSACTION in releaseRoutes)
        assertTrue(PiecerRoutes.TRANSACTION_SUCCESS in releaseRoutes)
        assertTrue(PiecerRoutes.REMINDER_SETTINGS in releaseRoutes)
        assertTrue(PiecerRoutes.REMINDER_STATUS in releaseRoutes)
        assertFalse(PiecerRoutes.CRASH_REPORT in releaseRoutes)
        assertTrue(PiecerRoutes.CRASH_REPORT in PiecerDestinations.registeredRoutes(crashDiagnosticsEnabled = true))
    }
}
