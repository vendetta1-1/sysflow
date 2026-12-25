package com.sysflow.sysflow.network.flow

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import app.cash.turbine.test
import com.sysflow.sysflow.network.NetworkState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.junit.jupiter.RobolectricExtension
import org.robolectric.shadows.ShadowNetworkCapabilities
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(RobolectricExtension::class)
class NetworkFlowTest {

    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
    }

    private val connectivityManager: ConnectivityManager
        get() = context.getSystemService(ConnectivityManager::class.java)

    @Test
    fun `is connected when default network is available`() = runTest {
        withNetworkFlow { flow ->
            flow.test {
                awaitItem().isConnected shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `has no internet without validated capability`() = runTest {
        withNetworkFlow { flow ->
            flow.test {
                val state = awaitItem()
                state.hasInternet shouldBe false
                state.isOnline shouldBe false
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `has internet when capability is validated`() = runTest {
        setInternetCapabilities()

        withNetworkFlow { flow ->
            flow.test {
                val state = awaitItem()
                state.hasInternet shouldBe true
                state.isOnline shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `updates state when internet becomes available`() = runTest {
        withNetworkFlow { flow ->
            flow.test {
                awaitItem().hasInternet shouldBe false

                setInternetCapabilities()
                shadowOf(Looper.getMainLooper()).idle()

                val state = awaitItem()
                state.isConnected shouldBe true
                state.hasInternet shouldBe true
                state.isOnline shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `is disconnected when default network is lost`() = runTest {
        withNetworkFlow { flow ->
            flow.test {
                awaitItem().isConnected shouldBe true

                shadowOf(connectivityManager).setDefaultNetworkActive(false)

                val state = awaitItem()
                state.isConnected shouldBe false
                state.hasInternet shouldBe false
                state.isOnline shouldBe false
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `unregisters network callback when flow stops`() = runTest {
        withNetworkFlow { flow ->
            flow.test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
        }

        shadowOf(connectivityManager).networkCallbacks.isEmpty() shouldBe true
    }

    @Test
    fun `reads fresh state after upstream restart`() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            val flow = context.networkFlow(scope).state

            flow.test {
                awaitItem().hasInternet shouldBe false
                cancelAndIgnoreRemainingEvents()
            }

            advanceTimeBy(5_001.milliseconds)
            runCurrent()

            setInternetCapabilities()

            val fresh = withTimeoutOrNull(1_000.milliseconds) { flow.first { it.hasInternet } }

            fresh shouldBe NetworkState(
                isConnected = true,
                hasInternet = true,
            )
        } finally {
            scope.cancel()
        }
    }

    private fun setInternetCapabilities() {
        val network = connectivityManager.activeNetwork ?: return
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(connectivityManager).setNetworkCapabilities(network, capabilities)
    }

    private suspend fun TestScope.withNetworkFlow(block: suspend (Flow<NetworkState>) -> Unit) {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            block(context.networkFlow(scope).state)
        } finally {
            scope.cancel()
        }
    }
}
