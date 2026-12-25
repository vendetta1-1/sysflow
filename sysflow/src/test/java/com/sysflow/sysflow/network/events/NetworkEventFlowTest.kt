package com.sysflow.sysflow.network.events

import app.cash.turbine.test
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.event.NetworkEvent
import com.sysflow.sysflow.network.event.networkEventFlow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkEventFlowTest {

    @Test
    fun `does not emit event on initial online state`() = runTest {
        val network = MutableStateFlow(
            NetworkState(
                isConnected = true,
                hasInternet = true,
            ),
        )
        networkEventFlow(network).test {
            advanceTimeBy(1000.milliseconds)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `does not emit event on initial offline state`() = runTest {
        val network = MutableStateFlow(
            NetworkState(
                isConnected = false,
                hasInternet = false,
            ),
        )
        networkEventFlow(network).test {
            advanceTimeBy(1000.milliseconds)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits NetworkLost when internet is lost`() = runTest {
        val network = MutableStateFlow(
            NetworkState(
                isConnected = true,
                hasInternet = true,
            ),
        )

        networkEventFlow(network).test {
            expectNoEvents()

            network.value = NetworkState(
                isConnected = false,
                hasInternet = false,
            )

            awaitItem() shouldBe NetworkEvent.NetworkLost

            expectNoEvents()
        }
    }

    @Test
    fun `emits NetworkRestored when internet becomes available`() = runTest {
        val network = MutableStateFlow(
            NetworkState(
                isConnected = false,
                hasInternet = false,
            ),
        )

        networkEventFlow(network).test {
            expectNoEvents()
            network.value = NetworkState(
                isConnected = true,
                hasInternet = true,
            )
            awaitItem() shouldBe NetworkEvent.NetworkRestored
            expectNoEvents()
        }
    }

    @Test
    fun `does not emit event when online status remains unchanged`() = runTest {
        val network = MutableStateFlow(
            NetworkState(
                isConnected = false,
                hasInternet = false,
            ),
        )
        networkEventFlow(network).test {
            expectNoEvents()
            network.value = network.value.copy(isConnected = true)
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `emits events in correct order on multiple network changes`() = runTest {
        val offline = NetworkState(isConnected = false, hasInternet = false)
        val online = NetworkState(isConnected = true, hasInternet = true)
        val network = MutableStateFlow(offline)
        networkEventFlow(network).test {
            expectNoEvents()
            repeat(2) {
                network.value = online
                awaitItem() shouldBe NetworkEvent.NetworkRestored
                network.value = offline
                awaitItem() shouldBe NetworkEvent.NetworkLost
            }
            expectNoEvents()
        }
    }
}
