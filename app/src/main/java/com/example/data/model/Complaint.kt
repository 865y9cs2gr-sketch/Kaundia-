package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ward: String = "",
    val village: String = "",
    val category: String = "",
    val details: String = "",
    val privacy: String = PrivacyMode.NAMED.storageKey,
    val reporterName: String = "",
    val reporterPhone: String = "",
    val status: String = ComplaintStatus.REVIEW.storageKey,
    val displayDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
