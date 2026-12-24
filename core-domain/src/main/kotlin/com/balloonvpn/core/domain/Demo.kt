package com.balloonvpn.core.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * The switches of the demo build. A production build binds [NoDemo], and every place that
 * labels something as simulated, or offers to simulate it, disappears with it.
 */
interface DemoControls {
    val enabled: Boolean
    val scenario: StateFlow<DemoScenario>
    fun set(change: (DemoScenario) -> DemoScenario)

    /** Stands in for the bank's page. */
    fun answerPayment(orderId: String, answer: DemoPayment)

    /** Drops the running connection, to see the app recover. */
    fun dropConnection()
    suspend fun reset()
}

enum class DemoConnection { WORKS, FAILS, DROPS }

enum class DemoSubscription { HEALTHY, EXPIRED, TRAFFIC_FINISHED, NONE }

enum class DemoPayment { SUCCEEDS, FAILS, CANCELLED, CONNECTION_LOST, SLOW_ACTIVATION }

enum class DemoMoment { NORMAL, NIGHT, BIRTHDAY, UPDATING }

data class DemoScenario(
    val offline: Boolean = false,
    val connection: DemoConnection = DemoConnection.WORKS,
    val subscription: DemoSubscription = DemoSubscription.HEALTHY,
    val moment: DemoMoment = DemoMoment.NORMAL,
    val backendDown: Boolean = false,
)

object NoDemo : DemoControls {
    override val enabled = false
    override val scenario = kotlinx.coroutines.flow.MutableStateFlow(DemoScenario())
    override fun set(change: (DemoScenario) -> DemoScenario) = Unit
    override fun answerPayment(orderId: String, answer: DemoPayment) = Unit
    override fun dropConnection() = Unit
    override suspend fun reset() = Unit
}
