package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ShizukuStatus
import com.example.core.shizuku.ShizukuManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to 36 for Robolectric 4.16.1 compatibility
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Capa Automático", context.getString(R.string.app_name))
        assertEquals("XTS AUTO ENGINE", context.getString(R.string.engine_name))
        assertEquals("XTS FxTatico", context.getString(R.string.developer_name))
    }

    @Test
    fun shizukuReportsNotInstalledInUnprivilegedTestEnv() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ShizukuManager(context)
        assertEquals(ShizukuStatus.NOT_INSTALLED, manager.refreshStatus())
    }

    @Test
    fun localizationResourcesResolveForPortugueseAndSpanish() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ptConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("pt-BR"))
        }
        val esConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("es"))
        }
        val ptCtx = context.createConfigurationContext(ptConfig)
        val esCtx = context.createConfigurationContext(esConfig)

        assertEquals("Painel", ptCtx.getString(R.string.nav_dashboard))
        assertEquals("Inicio", esCtx.getString(R.string.nav_dashboard))
    }
}
