package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApplianceCategory
import com.example.data.model.CategoryBreakdownSlice
import com.example.data.model.ChartMetricMode
import com.example.data.model.CurrencyOption
import com.example.data.model.HomeApplianceItem
import com.example.data.model.MonthlyTrendPoint
import com.example.data.model.buildSeasonalTrend
import com.example.data.model.defaultHomeAppliances
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Context.energyDashboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "energy_dashboard_preferences"
)

data class EnergyDashboardUiState(
    val appliances: List<HomeApplianceItem> = defaultHomeAppliances(),
    val currency: CurrencyOption = CurrencyOption.SAR,
    val ratePerKwh: Double = CurrencyOption.SAR.defaultRatePerKwh,
    val rateInput: String = "0.18",
    val metricMode: ChartMetricMode = ChartMetricMode.COST,
    val selectedBarId: String? = null,
    val selectedCategory: ApplianceCategory? = null,
    val selectedTrendIndex: Int = 2 // Peak summer month highlighted initially
) {
    val activeAppliances: List<HomeApplianceItem>
        get() = appliances.filter { it.isEnabled }

    val totalMonthlyKwh: Double
        get() = activeAppliances.sumOf { it.monthlyKwh }

    val totalDailyKwh: Double
        get() = totalMonthlyKwh / 30.0

    val totalMonthlyCost: Double
        get() = activeAppliances.sumOf { it.monthlyCost(ratePerKwh) }

    val highestConsumer: HomeApplianceItem?
        get() = activeAppliances.maxByOrNull { it.monthlyKwh }

    val rankedAppliances: List<HomeApplianceItem>
        get() = activeAppliances.sortedByDescending { it.monthlyKwh }

    val categorySlices: List<CategoryBreakdownSlice>
        get() {
            val total = totalMonthlyKwh
            if (total <= 0.0) return emptyList()
            return activeAppliances
                .groupBy { it.category }
                .map { (cat, list) ->
                    val kwh = list.sumOf { it.monthlyKwh }
                    CategoryBreakdownSlice(
                        category = cat,
                        monthlyKwh = kwh,
                        monthlyCost = kwh * ratePerKwh.coerceAtLeast(0.0),
                        percentage = (kwh / total) * 100.0
                    )
                }
                .sortedByDescending { it.monthlyKwh }
        }

    val seasonalTrend: List<MonthlyTrendPoint>
        get() = buildSeasonalTrend(appliances, ratePerKwh)
}

class EnergyDashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = application.applicationContext.energyDashboardDataStore

    private val _uiState = MutableStateFlow(EnergyDashboardUiState())
    val uiState: StateFlow<EnergyDashboardUiState> = _uiState.asStateFlow()

    init {
        loadSavedState()
    }

    private fun loadSavedState() {
        viewModelScope.launch {
            val prefs = dataStore.data.first()
            val savedCurrency = prefs[KEY_CURRENCY]?.let { code ->
                CurrencyOption.entries.firstOrNull { it.code == code }
            } ?: CurrencyOption.SAR
            val savedRate = prefs[KEY_RATE] ?: savedCurrency.defaultRatePerKwh
            val savedJson = prefs[KEY_APPLIANCES_JSON]
            val parsedAppliances = savedJson?.let(::decodeAppliances) ?: defaultHomeAppliances()

            _uiState.update {
                it.copy(
                    appliances = parsedAppliances,
                    currency = savedCurrency,
                    ratePerKwh = savedRate,
                    rateInput = formatRate(savedRate),
                    selectedBarId = parsedAppliances.firstOrNull { item -> item.isEnabled }?.id
                )
            }
        }
    }

    private fun persistState(state: EnergyDashboardUiState) {
        viewModelScope.launch {
            dataStore.edit { prefs ->
                prefs[KEY_CURRENCY] = state.currency.code
                prefs[KEY_RATE] = state.ratePerKwh
                prefs[KEY_APPLIANCES_JSON] = encodeAppliances(state.appliances)
            }
        }
    }

    fun selectCurrency(currency: CurrencyOption) {
        _uiState.update { current ->
            val updated = current.copy(
                currency = currency,
                ratePerKwh = currency.defaultRatePerKwh,
                rateInput = formatRate(currency.defaultRatePerKwh)
            )
            persistState(updated)
            updated
        }
    }

    fun updateRateInput(raw: String) {
        val normalized = raw.replace(',', '.')
        val parsed = normalized.toDoubleOrNull()
        _uiState.update { current ->
            val newRate = if (parsed != null && parsed in 0.0..20.0) parsed else current.ratePerKwh
            val updated = current.copy(rateInput = raw, ratePerKwh = newRate)
            if (parsed != null && parsed in 0.0..20.0) persistState(updated)
            updated
        }
    }

    fun selectMetricMode(mode: ChartMetricMode) {
        _uiState.update { it.copy(metricMode = mode) }
    }

    fun selectBar(applianceId: String?) {
        _uiState.update { current ->
            val next = if (current.selectedBarId == applianceId) null else applianceId
            current.copy(selectedBarId = next)
        }
    }

    fun selectCategory(category: ApplianceCategory?) {
        _uiState.update { current ->
            val next = if (current.selectedCategory == category) null else category
            current.copy(selectedCategory = next)
        }
    }

    fun selectTrendIndex(index: Int) {
        _uiState.update { it.copy(selectedTrendIndex = index.coerceIn(0, 5)) }
    }

    fun toggleAppliance(id: String) {
        _uiState.update { current ->
            val updatedList = current.appliances.map {
                if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it
            }
            val updated = current.copy(appliances = updatedList)
            persistState(updated)
            updated
        }
    }

    fun adjustHours(id: String, delta: Double) {
        _uiState.update { current ->
            val updatedList = current.appliances.map {
                if (it.id == id) {
                    val nextHours = (it.hoursPerDay + delta).coerceIn(0.25, 24.0)
                    val rounded = kotlin.math.round(nextHours * 4.0) / 4.0
                    it.copy(hoursPerDay = rounded)
                } else it
            }
            val updated = current.copy(appliances = updatedList)
            persistState(updated)
            updated
        }
    }

    fun addOrUpdateAppliance(item: HomeApplianceItem) {
        _uiState.update { current ->
            val exists = current.appliances.any { it.id == item.id }
            val updatedList = if (exists) {
                current.appliances.map { if (it.id == item.id) item else it }
            } else {
                listOf(item) + current.appliances
            }
            val updated = current.copy(
                appliances = updatedList,
                selectedBarId = item.id
            )
            persistState(updated)
            updated
        }
    }

    fun deleteAppliance(id: String) {
        _uiState.update { current ->
            val updatedList = current.appliances.filterNot { it.id == id }
            val updated = current.copy(
                appliances = updatedList,
                selectedBarId = if (current.selectedBarId == id) null else current.selectedBarId
            )
            persistState(updated)
            updated
        }
    }

    fun resetToDefaults() {
        _uiState.update { current ->
            val defaults = defaultHomeAppliances()
            val updated = current.copy(
                appliances = defaults,
                selectedBarId = defaults.firstOrNull()?.id,
                selectedCategory = null,
                selectedTrendIndex = 2
            )
            persistState(updated)
            updated
        }
    }

    private fun formatRate(rate: Double): String = String.format(java.util.Locale.US, "%.2f", rate)

    private fun encodeAppliances(list: List<HomeApplianceItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("nameAr", item.nameAr)
                    put("category", item.category.name)
                    put("wattageWatts", item.wattageWatts)
                    put("hoursPerDay", item.hoursPerDay)
                    put("quantity", item.quantity)
                    put("daysPerMonth", item.daysPerMonth)
                    put("isEnabled", item.isEnabled)
                }
            )
        }
        return array.toString()
    }

    private fun decodeAppliances(json: String): List<HomeApplianceItem>? {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val category = runCatching {
                        ApplianceCategory.valueOf(obj.getString("category"))
                    }.getOrDefault(ApplianceCategory.ENTERTAINMENT_OFFICE)
                    add(
                        HomeApplianceItem(
                            id = obj.getString("id"),
                            nameAr = obj.getString("nameAr"),
                            category = category,
                            wattageWatts = obj.getDouble("wattageWatts").coerceAtLeast(1.0),
                            hoursPerDay = obj.getDouble("hoursPerDay").coerceIn(0.1, 24.0),
                            quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                            daysPerMonth = obj.optInt("daysPerMonth", 30).coerceIn(1, 31),
                            isEnabled = obj.optBoolean("isEnabled", true)
                        )
                    )
                }
            }
        }.getOrNull()
    }

    companion object {
        private val KEY_APPLIANCES_JSON = stringPreferencesKey("appliances_json")
        private val KEY_CURRENCY = stringPreferencesKey("currency_code")
        private val KEY_RATE = doublePreferencesKey("rate_per_kwh")
    }
}
