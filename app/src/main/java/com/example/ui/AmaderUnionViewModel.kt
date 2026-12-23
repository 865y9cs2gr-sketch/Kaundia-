package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BanglaUtils
import com.example.data.model.CivicConstants
import com.example.data.model.Complaint
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintStatus
import com.example.data.model.PrivacyMode
import com.example.data.repository.ComplaintRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    HOME("home"),
    SUBMIT("submit"),
    TRACK("track"),
    MANAGE("manage")
}

data class ComplaintStats(
    val total: Int = 0,
    val reviewCount: Int = 0,
    val actionCount: Int = 0,
    val doneCount: Int = 0
)

data class SubmitFormState(
    val ward: String = "",
    val village: String = "",
    val category: String = "",
    val details: String = "",
    val privacyMode: PrivacyMode = PrivacyMode.NAMED,
    val reporterName: String = "",
    val reporterPhone: String = "",
    val consentAccepted: Boolean = false,
    val isSubmitting: Boolean = false,
    val wardError: String? = null,
    val villageError: String? = null,
    val categoryError: String? = null,
    val detailsError: String? = null,
    val nameError: String? = null,
    val phoneError: String? = null,
    val consentError: String? = null,
    val submittedComplaint: Complaint? = null
)

data class TrackUiState(
    val query: String = "",
    val hasSearched: Boolean = false,
    val searchedId: String = "",
    val foundComplaint: Complaint? = null
)

data class ManageUiState(
    val selectedFilter: ComplaintStatus? = null,
    val searchQuery: String = "",
    val filteredComplaints: List<Complaint> = emptyList(),
    val pendingDeleteComplaint: Complaint? = null,
    val editingComplaint: Complaint? = null,
    val editingDetailsText: String = "",
    val isSavingEdit: Boolean = false
)

sealed interface ComplaintsFeedState {
    data object Loading : ComplaintsFeedState
    data class Success(val items: List<Complaint>) : ComplaintsFeedState
    data class Error(val message: String) : ComplaintsFeedState
}

data class MainUiState(
    val activeTab: AppTab = AppTab.HOME,
    val isAdmin: Boolean = false,
    val userEmail: String = "",
    val userDisplayName: String = "",
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val complaints: List<Complaint> = emptyList(),
    val stats: ComplaintStats = ComplaintStats(),
    val form: SubmitFormState = SubmitFormState(),
    val track: TrackUiState = TrackUiState(),
    val manage: ManageUiState = ManageUiState(),
    val showSignOutDialog: Boolean = false
)

private data class LocalTransientState(
    val activeTab: AppTab = AppTab.HOME,
    val form: SubmitFormState = SubmitFormState(),
    val trackQuery: String = "",
    val hasSearchedTrack: Boolean = false,
    val searchedTrackId: String = "",
    val manageFilter: ComplaintStatus? = null,
    val manageSearchQuery: String = "",
    val pendingDeleteComplaint: Complaint? = null,
    val editingComplaint: Complaint? = null,
    val editingDetailsText: String = "",
    val isSavingEdit: Boolean = false,
    val showSignOutDialog: Boolean = false
)

class AmaderUnionViewModel(
    private val repository: ComplaintRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    initialIsAdmin: Boolean,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    private val isAdminFlow = MutableStateFlow(initialIsAdmin)
    private val localState = MutableStateFlow(
        LocalTransientState(
            form = SubmitFormState(reporterName = userDisplayName)
        )
    )
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val adminStream = MutableStateFlow(initialIsAdmin)
    private val refreshTrigger = MutableStateFlow(0)

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                repository.syncUserProfile(firebaseUser)
                val resolvedAdmin = repository.checkIsAdmin(firebaseUser)
                if (resolvedAdmin != isAdminFlow.value) {
                    isAdminFlow.value = resolvedAdmin
                    adminStream.value = resolvedAdmin
                }
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val complaintsFeed: StateFlow<ComplaintsFeedState> =
        combine(adminStream, refreshTrigger) { isAdmin, _ -> isAdmin }
            .flatMapLatest { isAdmin ->
                repository.observeComplaints(currentUserId, isAdmin)
                    .map<List<Complaint>, ComplaintsFeedState> { ComplaintsFeedState.Success(it) }
                    .onStart { emit(ComplaintsFeedState.Loading) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing complaints", rootError)
                        val msg = when {
                            rootError.message == "SERVER_TIMEOUT" ->
                                "সার্ভার থেকে সাড়া পেতে বেশি সময় লাগছে। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।"
                            firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                                "ডাটাবেস অনুমতি পাওয়া যায়নি। দয়া করে আবার সাইন ইন করুন।"
                            else ->
                                rootError.message ?: "সার্ভার থেকে তথ্য লোড করা যায়নি"
                        }
                        emit(ComplaintsFeedState.Error(msg))
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = ComplaintsFeedState.Loading
            )

    fun retryLoadComplaints() {
        refreshTrigger.update { it + 1 }
    }

    val uiState: StateFlow<MainUiState> = combine(
        complaintsFeed,
        localState,
        isAdminFlow
    ) { feed, transient, isAdmin ->
        val complaints = when (feed) {
            is ComplaintsFeedState.Success -> feed.items
            else -> emptyList()
        }
        val stats = ComplaintStats(
            total = complaints.size,
            reviewCount = complaints.count { ComplaintStatus.fromKey(it.status) == ComplaintStatus.REVIEW },
            actionCount = complaints.count { ComplaintStatus.fromKey(it.status) == ComplaintStatus.ACTION },
            doneCount = complaints.count { ComplaintStatus.fromKey(it.status) == ComplaintStatus.DONE }
        )

        val found = if (transient.hasSearchedTrack && transient.searchedTrackId.isNotEmpty()) {
            complaints.firstOrNull {
                BanglaUtils.normalizeTrackingId(it.id) == transient.searchedTrackId
            }
        } else {
            null
        }

        val query = transient.manageSearchQuery.trim().lowercase()
        val filtered = complaints.filter { item ->
            val matchesStatus = transient.manageFilter == null ||
                ComplaintStatus.fromKey(item.status) == transient.manageFilter
            val matchesQuery = query.isEmpty() ||
                item.id.lowercase().contains(query) ||
                item.village.lowercase().contains(query) ||
                item.category.lowercase().contains(query) ||
                item.details.lowercase().contains(query) ||
                item.ward.contains(query)
            matchesStatus && matchesQuery
        }

        MainUiState(
            activeTab = transient.activeTab,
            isAdmin = isAdmin,
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            isLoading = feed is ComplaintsFeedState.Loading,
            loadError = (feed as? ComplaintsFeedState.Error)?.message,
            complaints = complaints,
            stats = stats,
            form = transient.form,
            track = TrackUiState(
                query = transient.trackQuery,
                hasSearched = transient.hasSearchedTrack,
                searchedId = transient.searchedTrackId,
                foundComplaint = found
            ),
            manage = ManageUiState(
                selectedFilter = transient.manageFilter,
                searchQuery = transient.manageSearchQuery,
                filteredComplaints = filtered,
                pendingDeleteComplaint = transient.pendingDeleteComplaint,
                editingComplaint = transient.editingComplaint,
                editingDetailsText = transient.editingDetailsText,
                isSavingEdit = transient.isSavingEdit
            ),
            showSignOutDialog = transient.showSignOutDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(
            isAdmin = initialIsAdmin,
            userEmail = userEmail,
            userDisplayName = userDisplayName
        )
    )

    fun selectTab(tab: AppTab) {
        localState.update { it.copy(activeTab = tab) }
    }

    fun openSubmitWithCategory(category: ComplaintCategory) {
        localState.update { state ->
            state.copy(
                activeTab = AppTab.SUBMIT,
                form = state.form.copy(
                    category = category.labelBn,
                    categoryError = null,
                    submittedComplaint = null
                )
            )
        }
    }

    fun openTrackWithId(trackingId: String) {
        val normalized = BanglaUtils.normalizeTrackingId(trackingId)
        localState.update {
            it.copy(
                activeTab = AppTab.TRACK,
                trackQuery = normalized,
                hasSearchedTrack = true,
                searchedTrackId = normalized
            )
        }
    }

    // Form handlers
    fun onWardChange(value: String) {
        localState.update { it.copy(form = it.form.copy(ward = value, wardError = null)) }
    }

    fun onVillageChange(value: String) {
        if (value.length <= CivicConstants.MAX_VILLAGE_LENGTH) {
            localState.update { it.copy(form = it.form.copy(village = value, villageError = null)) }
        }
    }

    fun onCategoryChange(value: String) {
        localState.update { it.copy(form = it.form.copy(category = value, categoryError = null)) }
    }

    fun onDetailsChange(value: String) {
        if (value.length <= CivicConstants.MAX_DETAILS_LENGTH) {
            localState.update { it.copy(form = it.form.copy(details = value, detailsError = null)) }
        }
    }

    fun onPrivacyModeChange(mode: PrivacyMode) {
        localState.update {
            it.copy(
                form = it.form.copy(
                    privacyMode = mode,
                    nameError = if (mode == PrivacyMode.ANONYMOUS) null else it.form.nameError,
                    phoneError = if (mode == PrivacyMode.ANONYMOUS) null else it.form.phoneError
                )
            )
        }
    }

    fun onNameChange(value: String) {
        if (value.length <= CivicConstants.MAX_NAME_LENGTH) {
            localState.update { it.copy(form = it.form.copy(reporterName = value, nameError = null)) }
        }
    }

    fun onPhoneChange(value: String) {
        if (value.length <= CivicConstants.MAX_PHONE_LENGTH) {
            localState.update { it.copy(form = it.form.copy(reporterPhone = value, phoneError = null)) }
        }
    }

    fun onConsentChange(accepted: Boolean) {
        localState.update { it.copy(form = it.form.copy(consentAccepted = accepted, consentError = null)) }
    }

    fun startNewSubmission() {
        localState.update { it.copy(form = SubmitFormState(reporterName = userDisplayName)) }
    }

    fun submitComplaint() {
        val current = localState.value.form
        val isNamed = current.privacyMode == PrivacyMode.NAMED

        val wardError = if (current.ward.isBlank()) "ওয়ার্ড নির্বাচন করুন" else null
        val villageError = if (current.village.trim().isEmpty()) "গ্রাম বা এলাকার নাম লিখুন" else null
        val categoryError = if (current.category.isBlank()) "সমস্যার ধরন নির্বাচন করুন" else null
        val detailsError = if (current.details.trim().isEmpty()) "সমস্যার বিবরণ লিখুন" else null
        val nameError = if (isNamed && current.reporterName.trim().isEmpty()) "আপনার নাম লিখুন" else null
        val phoneError = if (isNamed && current.reporterPhone.trim().isEmpty()) "ফোন নম্বর লিখুন" else null
        val consentError = if (!current.consentAccepted) "জমা দেওয়ার আগে সম্মতি বক্সে টিক দিন" else null

        val hasErrors = listOf(
            wardError, villageError, categoryError, detailsError, nameError, phoneError, consentError
        ).any { it != null }

        if (hasErrors) {
            localState.update {
                it.copy(
                    form = it.form.copy(
                        wardError = wardError,
                        villageError = villageError,
                        categoryError = categoryError,
                        detailsError = detailsError,
                        nameError = nameError,
                        phoneError = phoneError,
                        consentError = consentError
                    )
                )
            }
            return
        }

        localState.update { it.copy(form = it.form.copy(isSubmitting = true)) }
        viewModelScope.launch {
            val result = repository.submitComplaint(
                ward = current.ward,
                village = current.village,
                category = current.category,
                details = current.details,
                privacyMode = current.privacyMode,
                reporterName = current.reporterName,
                reporterPhone = current.reporterPhone
            )
            result.onSuccess { saved ->
                localState.update {
                    it.copy(form = SubmitFormState(reporterName = userDisplayName, submittedComplaint = saved))
                }
                _events.emit("অভিযোগটি সার্ভারে জমা হয়েছে (${saved.id})")
            }.onFailure { err ->
                localState.update { it.copy(form = it.form.copy(isSubmitting = false)) }
                val message = if (err.message == "SUBMIT_TIMEOUT") {
                    "সার্ভারে জমা হতে বেশি সময় লাগছে। দয়া করে আবার চেষ্টা করুন।"
                } else {
                    err.localizedMessage ?: "অভিযোগ জমা দিতে সমস্যা হয়েছে"
                }
                _events.emit(message)
            }
        }
    }

    // Track handlers
    fun onTrackQueryChange(value: String) {
        localState.update {
            it.copy(
                trackQuery = value,
                hasSearchedTrack = if (value.isBlank()) false else it.hasSearchedTrack
            )
        }
    }

    fun executeTrackSearch() {
        val normalized = BanglaUtils.normalizeTrackingId(localState.value.trackQuery)
        if (normalized.isEmpty()) {
            localState.update { it.copy(hasSearchedTrack = false, searchedTrackId = "") }
            return
        }
        localState.update {
            it.copy(
                trackQuery = normalized,
                hasSearchedTrack = true,
                searchedTrackId = normalized
            )
        }
    }

    // Manage / Admin handlers
    fun onManageFilterChange(status: ComplaintStatus?) {
        localState.update { it.copy(manageFilter = status) }
    }

    fun onManageSearchChange(value: String) {
        localState.update { it.copy(manageSearchQuery = value) }
    }

    fun updateComplaintStatus(trackingId: String, status: ComplaintStatus) {
        viewModelScope.launch {
            repository.updateStatus(trackingId, status)
                .onSuccess { _events.emit("স্ট্যাটাস আপডেট হয়েছে: ${status.labelBn}") }
                .onFailure { _events.emit("স্ট্যাটাস আপডেট করতে অনুমতি বা নেটওয়ার্ক সমস্যা") }
        }
    }

    fun requestEditComplaint(complaint: Complaint) {
        localState.update {
            it.copy(editingComplaint = complaint, editingDetailsText = complaint.details)
        }
    }

    fun onEditDetailsTextChange(value: String) {
        if (value.length <= CivicConstants.MAX_DETAILS_LENGTH) {
            localState.update { it.copy(editingDetailsText = value) }
        }
    }

    fun dismissEditDialog() {
        localState.update { it.copy(editingComplaint = null, editingDetailsText = "", isSavingEdit = false) }
    }

    fun confirmEditComplaint() {
        val target = localState.value.editingComplaint ?: return
        val newText = localState.value.editingDetailsText.trim()
        if (newText.isEmpty()) return

        localState.update { it.copy(isSavingEdit = true) }
        viewModelScope.launch {
            repository.updateComplaintDetails(target.id, newText)
                .onSuccess {
                    localState.update { it.copy(editingComplaint = null, editingDetailsText = "", isSavingEdit = false) }
                    _events.emit("অভিযোগের বিবরণ আপডেট হয়েছে")
                }
                .onFailure {
                    localState.update { it.copy(isSavingEdit = false) }
                    _events.emit("বিবরণ আপডেট করা যায়নি")
                }
        }
    }

    fun requestDeleteComplaint(complaint: Complaint) {
        localState.update { it.copy(pendingDeleteComplaint = complaint) }
    }

    fun dismissDeleteDialog() {
        localState.update { it.copy(pendingDeleteComplaint = null) }
    }

    fun confirmDeleteComplaint() {
        val target = localState.value.pendingDeleteComplaint ?: return
        localState.update { it.copy(pendingDeleteComplaint = null) }
        viewModelScope.launch {
            repository.deleteComplaint(target.id)
                .onSuccess { _events.emit("অভিযোগ মুছে ফেলা হয়েছে") }
                .onFailure { _events.emit("অভিযোগ মুছতে সমস্যা হয়েছে") }
        }
    }

    fun requestSignOut() {
        localState.update { it.copy(showSignOutDialog = true) }
    }

    fun dismissSignOutDialog() {
        localState.update { it.copy(showSignOutDialog = false) }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(message)
    }

    class Factory(
        private val repository: ComplaintRepository,
        private val currentUserId: String,
        private val userDisplayName: String,
        private val userEmail: String,
        private val initialIsAdmin: Boolean,
        private val firebaseUser: FirebaseUser?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AmaderUnionViewModel::class.java)) {
                return AmaderUnionViewModel(
                    repository = repository,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    initialIsAdmin = initialIsAdmin,
                    firebaseUser = firebaseUser
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private companion object {
        const val TAG = "AmaderUnionVM"
    }
}
