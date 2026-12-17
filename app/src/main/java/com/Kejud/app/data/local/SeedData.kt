package com.kejud.app.data.local

/**
 * Data awal. Isi panduan pertolongan pertama disalin dari desain Figma (layar Panduan pertolongan);
 * isi medis perlu ditinjau tenaga medis sebelum dipakai di luar demo.
 * Data RS di bawah adalah CONTOH dari tiga RS pada dokumen PAIM; koordinat dan atribut perlu diverifikasi,
 * dan daftar perlu dilengkapi (PAIM: 10-15 RS per kota).
 */
object SeedData {
    const val DO = "DO"
    const val DONT = "DONT"
    const val MYTH = "MYTH"
    const val SEEK_HELP = "SEEK_HELP"
    const val BATH = "BATH"

    val firstAid: List<FirstAidStepEntity> = buildList {
        listOf(
            "Jauhkan benda keras, tajam, dan panas",
            "Beri alas lembut di bawah kepala",
            "Miringkan tubuh ke satu sisi",
            "Catat durasi bangkitan",
            "Dampingi sampai sadar penuh"
        ).forEachIndexed { i, t -> add(FirstAidStepEntity(section = DO, stepOrder = i, text = t)) }
        listOf(
            "Jangan masukkan benda apa pun ke mulut",
            "Jangan tahan atau kekang gerakan tubuh",
            "Jangan beri minum sebelum sadar penuh",
            "Jangan tinggalkan pasien sendirian"
        ).forEachIndexed { i, t -> add(FirstAidStepEntity(section = DONT, stepOrder = i, text = t)) }
        add(FirstAidStepEntity(section = MYTH, stepOrder = 0,
            text = "Mitos menelan lidah sendiri tidak benar. Benda di mulut justru mematahkan gigi atau menyumbat jalan napas."))
        add(FirstAidStepEntity(section = SEEK_HELP, stepOrder = 0,
            text = "Kejang lewat 5 menit, berulang tanpa pulih sadar, terjadi di dalam air, atau pasien cedera berat."))
        add(FirstAidStepEntity(section = BATH, stepOrder = 0,
            text = "Gunakan pancuran, jangan berendam. Jangan kunci pintu. Beri tahu orang rumah sebelum mandi."))
    }

    val hospitals: List<HospitalEntity> = listOf(
        HospitalEntity("rs-sardjito", "RSUP Dr. Sardjito", "Jl. Kesehatan No.1, Sekip, Sleman",
            -7.7686, 110.3733, true, true, 4.6, true, null, 0L),
        HospitalEntity("rs-jih", "RS JIH Yogyakarta", "Jl. Ring Road Utara, Condongcatur",
            -7.7566, 110.4083, true, false, 4.7, true, null, 0L),
        HospitalEntity("rs-sleman", "RSUD Sleman", "Jl. Bhayangkara No.48, Murangan",
            -7.7151, 110.3487, true, true, 4.2, true, null, 0L)
    )

    /** Panggil saat aplikasi mulai; hanya mengisi tabel yang masih kosong. */
    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.firstAidDao().count() == 0) db.firstAidDao().insertAll(firstAid)
        if (db.hospitalDao().count() == 0) db.hospitalDao().upsertAll(hospitals)
    }
}
