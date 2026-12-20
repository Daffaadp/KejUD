package com.kejud.app.domain.model

/** Data profil pasien yang dipakai kriteria C7 SAW. */
data class PatientProfile(
    val livesAlone: Boolean = false,
    /** Jumlah jenis obat antiepilepsi (OAE) yang dikonsumsi. */
    val medicationTypeCount: Int = 0
)
