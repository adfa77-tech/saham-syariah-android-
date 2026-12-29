package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.StockRepository
import com.example.domain.ai.LocalStockAiEngine
import com.example.domain.model.StockOverview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AiAnalysisVM"
private const val LOCAL_ENGINE_LABEL = "AI Lokal • Gratis Tanpa Kuota"

sealed interface AiUiState {
  data object Idle : AiUiState
  data object Loading : AiUiState
  data class Streaming(val text: String, val modelLabel: String) : AiUiState
  data class Success(val text: String, val modelLabel: String) : AiUiState
  data class Error(val message: String) : AiUiState
}

enum class AiPromptMode(val label: String) {
  FULL("Analisa Lengkap"),
  STRATEGY("Daytrade & Swing"),
  BANDAR("Akumulasi Bandar"),
  MARKET("Ringkasan ISSI")
}

class AiAnalysisViewModel(
  private val repository: StockRepository
) : ViewModel() {

  private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
  val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

  private val _selectedTicker = MutableStateFlow<String?>(null)
  val selectedTicker: StateFlow<String?> = _selectedTicker.asStateFlow()

  fun selectTicker(ticker: String?) {
    _selectedTicker.value = ticker?.uppercase()?.takeIf { it.isNotBlank() }
  }

  fun clearResult() {
    _uiState.value = AiUiState.Idle
  }

  fun analyzeStock(
    stock: StockOverview?,
    mode: AiPromptMode,
    allStocks: List<StockOverview>,
    customQuestion: String = ""
  ) {
    viewModelScope.launch {
      _uiState.value = AiUiState.Loading
      try {
        val fullText = withContext(Dispatchers.Default) {
          when {
            mode == AiPromptMode.MARKET || stock == null -> {
              val marketNews = runCatching {
                repository.fetchMarketWideNews("ISSI").getOrElse { emptyList() }
              }.getOrDefault(emptyList())
              LocalStockAiEngine.analyzeMarket(allStocks, marketNews, customQuestion)
            }
            else -> {
              val stockNews = runCatching {
                repository.getCachedNewsOnce(stock.ticker)
              }.getOrDefault(emptyList())
              when (mode) {
                AiPromptMode.FULL -> LocalStockAiEngine.analyzeStockFull(stock, stockNews, customQuestion)
                AiPromptMode.STRATEGY -> LocalStockAiEngine.analyzeStrategy(stock, stockNews, customQuestion)
                AiPromptMode.BANDAR -> LocalStockAiEngine.analyzeBandarFlow(stock, stockNews, customQuestion)
                AiPromptMode.MARKET -> LocalStockAiEngine.analyzeMarket(allStocks, stockNews, customQuestion)
              }
            }
          }
        }

        // Progressive section rendering for crisp readability with zero network/API quota
        val sections = fullText.split("\n\n")
        val builder = StringBuilder()
        for ((index, section) in sections.withIndex()) {
          if (index > 0) builder.append("\n\n")
          builder.append(section)
          _uiState.value = AiUiState.Streaming(builder.toString(), LOCAL_ENGINE_LABEL)
          if (index < sections.lastIndex) delay(45L)
        }
        _uiState.value = AiUiState.Success(fullText, LOCAL_ENGINE_LABEL)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Local stock AI analysis failed", e)
        _uiState.value = AiUiState.Error(
          e.localizedMessage ?: "Terjadi kendala saat menghitung analisa lokal."
        )
      }
    }
  }

  class Factory(private val repository: StockRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return AiAnalysisViewModel(repository) as T
    }
  }
}
