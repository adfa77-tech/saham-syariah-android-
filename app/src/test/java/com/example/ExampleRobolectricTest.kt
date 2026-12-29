package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UniverseCsvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun readAppNameFromContext() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Sinyal Jual beli saham ISSI", appName)
  }

  @Test
  fun bundledCsvAssetsContainFullIssiAndJii70Universes() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val issiRaw = context.assets.open("issi_terbaru.csv").bufferedReader(Charsets.UTF_8).use { it.readText() }
    val jii70Raw = context.assets.open("jii70_terbaru.csv").bufferedReader(Charsets.UTF_8).use { it.readText() }

    val issiList = UniverseCsvParser.parseIssiCsv(issiRaw)
    val jii70List = UniverseCsvParser.parseJii70Csv(jii70Raw)

    assertEquals(342, issiList.size)
    assertEquals(70, jii70List.size)
    assertTrue(jii70List.any { it.ticker == "TLKM" })
    assertTrue(issiList.any { it.ticker == "AADI" })
  }
}
