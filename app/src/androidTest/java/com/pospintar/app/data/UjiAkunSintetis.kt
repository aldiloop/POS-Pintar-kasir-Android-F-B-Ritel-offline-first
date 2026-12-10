package com.pospintar.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pospintar.app.util.SecureStore
import java.io.File
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Perlengkapan uji C-01 dengan data sintetis: database Room+SQLCipher sementara (file uji, bukan
 * database aplikasi) dan SecureStore di memori (bukan EncryptedSharedPreferences aplikasi).
 */
internal class SecureStoreMemori : SecureStore {
    private val isi = HashMap<String, Any>()
    override fun ambilString(kunci: String): String? = isi[kunci] as? String
    override fun simpanString(kunci: String, nilai: String) { isi[kunci] = nilai }
    override fun ambilBytes(kunci: String): ByteArray? = (isi[kunci] as? ByteArray)?.clone()
    override fun simpanBytes(kunci: String, nilai: ByteArray) { isi[kunci] = nilai.clone() }
    override fun hapus(kunci: String) { isi.remove(kunci) }
    override fun ada(kunci: String): Boolean = isi.containsKey(kunci)
    override fun hapusSemua() = isi.clear()
}

internal object UjiAkunSintetis {
    const val OUTLET = "o-uji"
    const val OUTLET_LAIN = "o-lain"

    fun konteks(): Context = ApplicationProvider.getApplicationContext()

    fun bukaDb(nama: String): AppDatabase {
        System.loadLibrary("sqlcipher")
        hapusDb(nama)
        return Room.databaseBuilder(konteks(), AppDatabase::class.java, nama)
            .openHelperFactory(SupportOpenHelperFactory("uji-sintetis".toByteArray()))
            .build()
    }

    fun hapusDb(nama: String) {
        val f = konteks().getDatabasePath(nama)
        f.delete()
        File(f.path + "-wal").delete()
        File(f.path + "-shm").delete()
        File(f.path + "-journal").delete()
    }

    fun user(id: String, peran: Peran, outletId: String? = OUTLET, aktif: Boolean = true) =
        User(id = id, outletId = outletId, nama = "Uji $id", peran = peran, aktif = aktif, createdAt = 1L, updatedAt = 1L)
}
