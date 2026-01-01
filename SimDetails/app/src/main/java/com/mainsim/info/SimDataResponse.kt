package com.mainsim.info

// In your SimDataResponse.kt file

import com.google.gson.annotations.SerializedName

data class SimDataResponse(
    @SerializedName("nbr")
    val phoneNumber: String?,

    @SerializedName("nam")
    val name: String?,

    @SerializedName("cni")
    val cnic: String?,

    @SerializedName("adr")
    val address: String?
)
