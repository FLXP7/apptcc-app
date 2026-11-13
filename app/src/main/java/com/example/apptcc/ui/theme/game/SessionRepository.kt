package com.example.apptcc.ui.game

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import org.json.JSONObject

object SecureSessionStore {
    private const val PREFS_FILE = "ludiko_secure_session"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private var appContext: Context? = null
    private var memoryRefreshToken: String? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun preferences(): SharedPreferences? {
        val ctx = appContext ?: return null
        return try {
            EncryptedSharedPreferences.create(
                PREFS_FILE,
                MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
                ctx,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            ctx.deleteSharedPreferences(PREFS_FILE)
            runCatching {
                EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
                    ctx,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrNull()
        }
    }

    fun saveRefreshToken(value: String?) {
        val normalized = value?.takeIf { it.isNotBlank() }
        memoryRefreshToken = normalized
        val prefs = preferences() ?: return
        prefs.edit().apply {
            if (normalized == null) remove(KEY_REFRESH_TOKEN) else putString(KEY_REFRESH_TOKEN, normalized)
        }.commit()
    }

    fun readRefreshToken(): String? =
        memoryRefreshToken ?: preferences()?.getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }?.also {
            memoryRefreshToken = it
        }

    fun hasRefreshToken(): Boolean = !readRefreshToken().isNullOrBlank()
}

interface AuthRepository {
    val isAuthenticated: Boolean
    suspend fun login(email: String, password: String): List<GameChild>
    suspend fun register(name: String, email: String, cpf: String, password: String)
    suspend fun profiles(): List<GameChild>
    suspend fun createChild(name: String, birthIso: String, schoolYear: String): GameChild
    suspend fun syncChild(context: Context, child: GameChild): Int
    fun selectChild(child: GameChild?)
    fun logout()
}

object DefaultAuthRepository : AuthRepository {
    override val isAuthenticated: Boolean
        get() = GameApi.token != null

    override suspend fun login(email: String, password: String): List<GameChild> =
        GameApi.login(email, password)

    override suspend fun register(name: String, email: String, cpf: String, password: String) =
        GameApi.register(name, email, cpf, password)

    override suspend fun profiles(): List<GameChild> =
        GameApi.profiles()

    override suspend fun createChild(name: String, birthIso: String, schoolYear: String): GameChild =
        GameApi.createChild(name, birthIso, schoolYear)

    override suspend fun syncChild(context: Context, child: GameChild): Int =
        GameApi.sync(context, child)

    override fun selectChild(child: GameChild?) {
        GameApi.child = child
    }

    override fun logout() =
        GameApi.logout()
}

interface HomeCatalogRepository {
    val activeChild: GameChild?
    val availableGameSlugs: Set<String>
    suspend fun loadCatalog(context: Context, child: GameChild): JSONObject
    suspend fun saveAvatar(childId: String, avatar: ChildAvatar): ChildAvatar
}

object DefaultHomeCatalogRepository : HomeCatalogRepository {
    override val activeChild: GameChild?
        get() = GameApi.child

    override val availableGameSlugs: Set<String>
        get() = GameApi.availableGames.keys

    override suspend fun loadCatalog(context: Context, child: GameChild): JSONObject =
        GameApi.catalog(context, child)

    override suspend fun saveAvatar(childId: String, avatar: ChildAvatar): ChildAvatar =
        GameApi.saveAvatar(childId, avatar)
}
