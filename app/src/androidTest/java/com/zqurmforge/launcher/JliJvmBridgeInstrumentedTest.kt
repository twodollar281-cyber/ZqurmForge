package com.zqurmforge.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zqurmforge.core.JavaRuntimeProvisioner
import com.zqurmforge.core.NativeJvmBridge
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JliJvmBridgeInstrumentedTest {
    @Test
    fun launchesProvisionedAndroidOpenJdkThroughJli() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val runtime = JavaRuntimeProvisioner.install(context, 17)

        val exitCode = NativeJvmBridge.launch(
            runtime.home.absolutePath,
            context.filesDir.absolutePath,
            context.cacheDir.absolutePath,
            arrayOf("-version")
        )

        assertEquals("OpenJDK JLI -version smoke test must exit successfully", 0, exitCode)
    }
}
