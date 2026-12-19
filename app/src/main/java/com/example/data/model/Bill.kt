package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Bill(
    @DocumentId val id: String = "",
    val name: String = "",
    val amount: Double = 0.0,
    val orderIndex: Int = 0,
    @get:PropertyName("isSavings") @PropertyName("isSavings") val isSavings: Boolean = false,
    @get:PropertyName("isLoan") @PropertyName("isLoan") val isLoan: Boolean = false,
    @get:PropertyName("isSubscription") @PropertyName("isSubscription") val isSubscription: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
