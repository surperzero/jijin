package com.xianmu.app.ui.home

import androidx.lifecycle.ViewModel
import com.xianmu.app.data.model.FlashNews
import com.xianmu.app.data.model.Portfolio
import com.xianmu.app.data.remote.SocialApi
import com.xianmu.app.data.remote.TradeApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tradeApi: TradeApi,
    private val socialApi: SocialApi
) : ViewModel() {

    private val _portfolios = MutableStateFlow<List<Portfolio>>(emptyList())
    val portfolios = _portfolios.asStateFlow()

    private val _flashNews = MutableStateFlow<List<FlashNews>>(emptyList())
    val flashNews = _flashNews.asStateFlow()

    suspend fun load() {
        try {
            val pRes = tradeApi.getPortfolioList()
            if (pRes.code == 200) _portfolios.value = pRes.data ?: emptyList()
        } catch (_: Exception) {}
        try {
            val nRes = socialApi.getFlashNews()
            if (nRes.code == 200) _flashNews.value = nRes.data ?: emptyList()
        } catch (_: Exception) {}
    }
}
