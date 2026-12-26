package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.base.FirestoreEmulatorTestBase
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleRobolectricTest : FirestoreEmulatorTestBase() {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("أدوات الكهرباء", appName)
  }
}
