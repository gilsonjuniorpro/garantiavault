package com.garantiavault.app.data.network

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

enum class LatencyMode(
    val labelPt: String,
    val shortLabelPt: String,
    val rangeMs: LongRange
) {
    INSTANT("Instantânea (0ms)", "0ms", 0L..0L),
    NORMAL("Normal (300ms)", "300ms", 250L..450L),
    SLOW("Lenta (1500ms)", "1500ms", 1400L..1600L)
}

data class DemoNetworkConfig(
    val latencyMode: LatencyMode = LatencyMode.NORMAL,
    val simulateNextError: Boolean = false
)

class SimulatedNetworkException(
    message: String = "Não foi possível sincronizar os dados agora. Verifique sua conexão e tente novamente."
) : Exception(message)

/**
 * Simulador de latência e falhas de rede utilizado na Fase 1 para validar
 * estados de carregamento (skeletons), resiliência e tratamento de erros na UI.
 */
class MockNetworkSimulator(
    initialMode: LatencyMode = LatencyMode.NORMAL
) {
    private val _config = MutableStateFlow(DemoNetworkConfig(latencyMode = initialMode))
    val config: StateFlow<DemoNetworkConfig> = _config.asStateFlow()

    fun setLatencyMode(mode: LatencyMode) {
        _config.update { it.copy(latencyMode = mode) }
    }

    fun setSimulateNextError(enabled: Boolean) {
        _config.update { it.copy(simulateNextError = enabled) }
    }

    suspend fun <T> execute(block: suspend () -> T): T {
        val current = _config.value
        val delayMs = computeDelayMs(current.latencyMode)
        if (delayMs > 0L) {
            delay(delayMs)
        }

        if (consumeErrorFlag()) {
            throw SimulatedNetworkException()
        }

        return block()
    }

    private fun consumeErrorFlag(): Boolean {
        var shouldFail = false
        _config.update { state ->
            if (state.simulateNextError) {
                shouldFail = true
                state.copy(simulateNextError = false)
            } else {
                state
            }
        }
        return shouldFail
    }

    private fun computeDelayMs(mode: LatencyMode): Long {
        val range = mode.rangeMs
        if (range.first == range.last) return range.first
        return Random.nextLong(range.first, range.last + 1L)
    }
}
