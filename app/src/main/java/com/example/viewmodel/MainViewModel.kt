package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.billing.BillingGateway
import com.example.data.billing.CommercialPlan
import com.example.data.billing.ModularSubscriptionGateway
import com.example.data.firebase.AutoDataRepository
import com.example.data.local.LanguagePreferences
import com.example.localization.LanguageMode
import com.example.localization.normalizeTurkishSearch
import com.example.model.OemPartLookupResult
import com.example.model.SkeletonPartSpec
import com.example.model.SkeletonSection
import com.example.model.UserLicenseProfile
import com.example.model.VehicleTechnicalData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VehicleDetailTab {
    OVERVIEW_TIRES,
    FLUIDS,
    MAINTENANCE,
    SKELETON,
}

data class SkeletonCatalogNode(
    val partKey: String,
    val number: Int,
    val section: SkeletonSection,
    val defaultNameTr: String,
    val defaultNameEn: String,
    val searchKeywords: List<String>,
)

object SkeletonCatalog {
    val allNodes: List<SkeletonCatalogNode> = listOf(
        // Exterior Body Skeleton (01..13)
        SkeletonCatalogNode("front_bumper", 1, SkeletonSection.EXTERIOR, "Ön Tampon", "Front Bumper", listOf("on tampon", "tampon", "front bumper", "bumper")),
        SkeletonCatalogNode("hood", 2, SkeletonSection.EXTERIOR, "Motor Kaputu", "Engine Hood", listOf("kaput", "motor kaputu", "hood", "bonnet")),
        SkeletonCatalogNode("front_left_fender", 3, SkeletonSection.EXTERIOR, "Sol Ön Çamurluk", "Front Left Fender", listOf("sol on camurluk", "sol camurluk", "camurluk", "front left fender", "left fender", "fender")),
        SkeletonCatalogNode("front_right_fender", 4, SkeletonSection.EXTERIOR, "Sağ Ön Çamurluk", "Front Right Fender", listOf("sag on camurluk", "sag camurluk", "front right fender", "right fender")),
        SkeletonCatalogNode("windshield_a_pillars", 5, SkeletonSection.EXTERIOR, "Ön Cam & A Direkleri", "Windshield & A-Pillars", listOf("on cam", "a direk", "a diregi", "windshield", "a pillar", "pillar")),
        SkeletonCatalogNode("roof_b_pillars", 6, SkeletonSection.EXTERIOR, "Tavan Sacı & B Direkleri", "Roof Panel & B-Pillars", listOf("tavan", "tavan saci", "b direk", "roof", "b pillar")),
        SkeletonCatalogNode("front_left_door", 7, SkeletonSection.EXTERIOR, "Sol Ön Kapı", "Front Left Door", listOf("sol on kapi", "on kapi", "kapi", "front left door", "door")),
        SkeletonCatalogNode("front_right_door", 8, SkeletonSection.EXTERIOR, "Sağ Ön Kapı", "Front Right Door", listOf("sag on kapi", "front right door")),
        SkeletonCatalogNode("rear_left_door", 9, SkeletonSection.EXTERIOR, "Sol Arka Kapı", "Rear Left Door", listOf("sol arka kapi", "arka kapi", "rear left door")),
        SkeletonCatalogNode("rear_right_door", 10, SkeletonSection.EXTERIOR, "Sağ Arka Kapı", "Rear Right Door", listOf("sag arka kapi", "rear right door")),
        SkeletonCatalogNode("c_pillars_quarter", 11, SkeletonSection.EXTERIOR, "C Direkleri & Arka Çamurluk", "C-Pillars & Rear Quarter", listOf("arka camurluk", "c direk", "quarter", "c pillar")),
        SkeletonCatalogNode("rear_bumper_tailgate", 12, SkeletonSection.EXTERIOR, "Arka Tampon & Bagaj", "Rear Bumper & Tailgate", listOf("arka tampon", "bagaj", "bagaj kapagi", "rear bumper", "tailgate", "trunk")),
        SkeletonCatalogNode("chassis_rails", 13, SkeletonSection.EXTERIOR, "Şasi Kolları & Travers", "Chassis Rails & Crossmember", listOf("sasi", "sasi kolu", "travers", "chassis", "rail", "frame")),
        // Interior Cabin Skeleton (14..20)
        SkeletonCatalogNode("dashboard_torpido", 14, SkeletonSection.INTERIOR, "Torpido & Göğüs Konsolu", "Dashboard & Instrument Panel", listOf("torpido", "gogus", "konsol", "dashboard", "dash", "instrument")),
        SkeletonCatalogNode("steering_column", 15, SkeletonSection.INTERIOR, "Direksiyon Kolonu & Airbag", "Steering Column & Airbag", listOf("direksiyon", "airbag", "kolon", "steering", "wheel")),
        SkeletonCatalogNode("center_console", 16, SkeletonSection.INTERIOR, "Orta Konsol & Vites Grubu", "Center Console & Shifter", listOf("orta konsol", "vites", "kolcak", "center console", "shifter", "console")),
        SkeletonCatalogNode("front_left_seat", 17, SkeletonSection.INTERIOR, "Sol Ön Koltuk İskeleti", "Front Left Seat Frame", listOf("sol koltuk", "surucu koltugu", "koltuk", "front left seat", "driver seat", "seat")),
        SkeletonCatalogNode("front_right_seat", 18, SkeletonSection.INTERIOR, "Sağ Ön Koltuk İskeleti", "Front Right Seat Frame", listOf("sag koltuk", "yolcu koltugu", "front right seat", "passenger seat")),
        SkeletonCatalogNode("rear_seat_bench", 19, SkeletonSection.INTERIOR, "Arka Koltuk Grubu", "Rear Seat Bench & Frame", listOf("arka koltuk", "rear seat", "bench")),
        SkeletonCatalogNode("door_trim_panels", 20, SkeletonSection.INTERIOR, "Kapı İç Trim Panelleri", "Door Interior Trim Panels", listOf("kapi trim", "ic trim", "kapi dosemesi", "door trim", "trim")),
    )

    fun findBestMatch(query: String): SkeletonCatalogNode? {
        val q = normalizeTurkishSearch(query)
        if (q.length < 2) return null
        return allNodes.firstOrNull { node ->
            normalizeTurkishSearch(node.defaultNameTr).contains(q) ||
                normalizeTurkishSearch(node.defaultNameEn).contains(q) ||
                node.searchKeywords.any { it.contains(q) || q.contains(it) }
        }
    }
}

class MainViewModel(
    private val repository: AutoDataRepository,
    private val languagePreferences: LanguagePreferences,
    private val currentUserId: String,
) : ViewModel() {

    companion object {
        private const val TAG = "MainViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    val billingGateway: BillingGateway = ModularSubscriptionGateway(repository)

    val languageMode: StateFlow<LanguageMode> = languagePreferences.languageModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LanguageMode.BILINGUAL,
        )

    val userProfile: StateFlow<UiState<UserLicenseProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserLicenseProfile?, UiState<UserLicenseProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val recentVehicles: StateFlow<List<VehicleTechnicalData>> = repository.observeRecentVehicles(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing recent vehicles", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val recentOemParts: StateFlow<List<OemPartLookupResult>> = repository.observeRecentOemParts(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing recent OEM parts", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    private val _vinInput = MutableStateFlow("")
    val vinInput: StateFlow<String> = _vinInput.asStateFlow()

    val vinPreview: StateFlow<com.example.data.remote.OpenVinDecodePreview> = _vinInput
        .map { com.example.data.remote.OpenVinStandardDecoder.decodePreview(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = com.example.data.remote.OpenVinStandardDecoder.decodePreview(""),
        )

    private val _selectedCycleYear = MutableStateFlow<Int?>(null)
    val selectedCycleYear: StateFlow<Int?> = _selectedCycleYear.asStateFlow()

    private val _oemInput = MutableStateFlow("")
    val oemInput: StateFlow<String> = _oemInput.asStateFlow()

    private val _vehicleState = MutableStateFlow<UiState<VehicleTechnicalData>>(UiState.Idle)
    val vehicleState: StateFlow<UiState<VehicleTechnicalData>> = _vehicleState.asStateFlow()

    private val _oemState = MutableStateFlow<UiState<OemPartLookupResult>>(UiState.Idle)
    val oemState: StateFlow<UiState<OemPartLookupResult>> = _oemState.asStateFlow()

    private val _activeVehicleTab = MutableStateFlow(VehicleDetailTab.OVERVIEW_TIRES)
    val activeVehicleTab: StateFlow<VehicleDetailTab> = _activeVehicleTab.asStateFlow()

    private val _mileageInput = MutableStateFlow("55000")
    val mileageInput: StateFlow<String> = _mileageInput.asStateFlow()

    private val _skeletonSection = MutableStateFlow(SkeletonSection.EXTERIOR)
    val skeletonSection: StateFlow<SkeletonSection> = _skeletonSection.asStateFlow()

    private val _skeletonSearchQuery = MutableStateFlow("")
    val skeletonSearchQuery: StateFlow<String> = _skeletonSearchQuery.asStateFlow()

    private val _selectedSkeletonPartKey = MutableStateFlow<String?>("front_left_fender")
    val selectedSkeletonPartKey: StateFlow<String?> = _selectedSkeletonPartKey.asStateFlow()

    private val _showPaywallSheet = MutableStateFlow(false)
    val showPaywallSheet: StateFlow<Boolean> = _showPaywallSheet.asStateFlow()

    private val _billingBusy = MutableStateFlow(false)
    val billingBusy: StateFlow<Boolean> = _billingBusy.asStateFlow()

    private val _billingMessage = MutableStateFlow<String?>(null)
    val billingMessage: StateFlow<String?> = _billingMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
        }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            languagePreferences.setLanguageMode(mode)
        }
    }

    fun onVinInputChange(value: String) {
        val cleaned = value.uppercase(java.util.Locale.ROOT)
            .filter { (it in 'A'..'Z') || (it in '0'..'9') || it == '-' }
            .take(17)
        if (cleaned != _vinInput.value) {
            _selectedCycleYear.value = null
        }
        _vinInput.value = cleaned
    }

    fun selectCycleYear(year: Int?) {
        _selectedCycleYear.value = year
    }

    fun onOemInputChange(value: String) {
        _oemInput.value = value.uppercase(java.util.Locale.ROOT).take(32)
    }

    fun submitVinSearch(customVin: String? = null, forceRefresh: Boolean = false) {
        val target = (customVin ?: _vinInput.value).trim().uppercase(java.util.Locale.ROOT)
        _vinInput.value = target
        val cycleYear = _selectedCycleYear.value
        viewModelScope.launch {
            _vehicleState.value = UiState.Loading
            val res = repository.lookupVin(
                userId = currentUserId,
                rawVin = target,
                forceRefresh = forceRefresh,
                preferredYear = cycleYear,
            )
            res.fold(
                onSuccess = { data ->
                    _vehicleState.value = UiState.Success(data)
                    _activeVehicleTab.value = VehicleDetailTab.OVERVIEW_TIRES
                },
                onFailure = { err ->
                    _vehicleState.value = UiState.Error(
                        err.localizedMessage ?: "Araç verisi alınamadı / Failed to decode VIN"
                    )
                },
            )
        }
    }

    fun openCachedVehicle(vehicle: VehicleTechnicalData) {
        _vinInput.value = vehicle.vin
        _vehicleState.value = UiState.Success(vehicle)
        _activeVehicleTab.value = VehicleDetailTab.OVERVIEW_TIRES
    }

    fun clearVehicleResult() {
        _vehicleState.value = UiState.Idle
    }

    fun submitOemSearch(customCode: String? = null, forceRefresh: Boolean = false) {
        val target = (customCode ?: _oemInput.value).trim().uppercase()
        _oemInput.value = target
        viewModelScope.launch {
            _oemState.value = UiState.Loading
            val res = repository.lookupOemPart(currentUserId, target, forceRefresh)
            res.fold(
                onSuccess = { data ->
                    _oemState.value = UiState.Success(data)
                },
                onFailure = { err ->
                    _oemState.value = UiState.Error(
                        err.localizedMessage ?: "OEM parça sorgulanamadı / Failed to lookup OEM code"
                    )
                },
            )
        }
    }

    fun openCachedOem(oem: OemPartLookupResult) {
        _oemInput.value = oem.oemCode
        _oemState.value = UiState.Success(oem)
    }

    fun clearOemResult() {
        _oemState.value = UiState.Idle
    }

    fun setVehicleTab(tab: VehicleDetailTab) {
        _activeVehicleTab.value = tab
    }

    fun onMileageChange(km: String) {
        _mileageInput.value = km.filter { it.isDigit() }.take(7)
    }

    fun setSkeletonSection(section: SkeletonSection) {
        _skeletonSection.value = section
    }

    fun selectSkeletonPart(partKey: String) {
        val node = SkeletonCatalog.allNodes.firstOrNull { it.partKey == partKey }
        if (node != null) {
            _skeletonSection.value = node.section
        }
        _selectedSkeletonPartKey.value = partKey
    }

    fun onSkeletonSearchChange(query: String) {
        _skeletonSearchQuery.value = query
        val match = SkeletonCatalog.findBestMatch(query)
        if (match != null) {
            _skeletonSection.value = match.section
            _selectedSkeletonPartKey.value = match.partKey
        }
    }

    fun resolveSkeletonPartSpec(vehicle: VehicleTechnicalData, partKey: String): SkeletonPartSpec {
        val found = vehicle.skeletonParts.firstOrNull { it.partKey == partKey }
        val catalogNode = SkeletonCatalog.allNodes.firstOrNull { it.partKey == partKey }
        return if (found != null) {
            found
        } else {
            SkeletonPartSpec(
                partKey = partKey,
                oemCode = "${vehicle.make.take(3).uppercase()}-${partKey.take(4).uppercase()}-${vehicle.year}",
                nameTr = catalogNode?.defaultNameTr ?: partKey,
                nameEn = catalogNode?.defaultNameEn ?: partKey,
                notesTr = "Standart OEM eşleşmesi",
                notesEn = "Standard OEM mapping",
            )
        }
    }

    fun setPaywallVisible(visible: Boolean) {
        _showPaywallSheet.value = visible
        if (!visible) _billingMessage.value = null
    }

    fun purchaseProPlan(plan: CommercialPlan) {
        viewModelScope.launch {
            _billingBusy.value = true
            _billingMessage.value = null
            val result = billingGateway.purchasePlan(currentUserId, plan)
            _billingBusy.value = false
            result.fold(
                onSuccess = {
                    _billingMessage.value = "Pro lisans başarıyla aktif edildi! / Pro license activated!"
                },
                onFailure = { e ->
                    _billingMessage.value = e.localizedMessage ?: "Lisans güncellenemedi / License update failed"
                },
            )
        }
    }
}
