package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.salisDataStore by preferencesDataStore(name = "salis_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val otpAutoDeletePolicy: OtpAutoDeletePolicy = OtpAutoDeletePolicy.OFF,
    val defaultSimSlot: Int = 0,
    val sim1CustomLabel: String = "",
    val sim2CustomLabel: String = "",
    val vaultPinHash: String = "",
    val vaultPinSalt: String = "",
    val muteSpamNotifications: Boolean = true,
    val autoCleanOtpEnabled: Boolean = false
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OTP_DELETE_POLICY = stringPreferencesKey("otp_delete_policy")
        val DEFAULT_SIM_SLOT = intPreferencesKey("default_sim_slot")
        val SIM1_LABEL = stringPreferencesKey("sim1_label")
        val SIM2_LABEL = stringPreferencesKey("sim2_label")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val MUTE_SPAM = booleanPreferencesKey("mute_spam_notifications")
    }

    val preferences: Flow<UserPreferences> = context.salisDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val otpPolicy = prefs[Keys.OTP_DELETE_POLICY]?.let {
            runCatching { OtpAutoDeletePolicy.valueOf(it) }.getOrNull()
        } ?: OtpAutoDeletePolicy.OFF
        UserPreferences(
            themeMode = theme,
            otpAutoDeletePolicy = otpPolicy,
            defaultSimSlot = prefs[Keys.DEFAULT_SIM_SLOT] ?: 0,
            sim1CustomLabel = prefs[Keys.SIM1_LABEL] ?: "",
            sim2CustomLabel = prefs[Keys.SIM2_LABEL] ?: "",
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH] ?: "",
            vaultPinSalt = prefs[Keys.VAULT_PIN_SALT] ?: "",
            muteSpamNotifications = prefs[Keys.MUTE_SPAM] ?: true,
            autoCleanOtpEnabled = otpPolicy != OtpAutoDeletePolicy.OFF
        )
    }

    suspend fun getOnce(): UserPreferences = preferences.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.salisDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOtpAutoDeletePolicy(policy: OtpAutoDeletePolicy) {
        context.salisDataStore.edit { it[Keys.OTP_DELETE_POLICY] = policy.name }
    }

    suspend fun setDefaultSimSlot(slot: Int) {
        context.salisDataStore.edit { it[Keys.DEFAULT_SIM_SLOT] = slot.coerceIn(0, 1) }
    }

    suspend fun setSimLabels(sim1: String, sim2: String) {
        context.salisDataStore.edit {
            it[Keys.SIM1_LABEL] = sim1.trim().take(20)
            it[Keys.SIM2_LABEL] = sim2.trim().take(20)
        }
    }

    suspend fun setVaultPin(hash: String, salt: String) {
        context.salisDataStore.edit {
            it[Keys.VAULT_PIN_HASH] = hash
            it[Keys.VAULT_PIN_SALT] = salt
        }
    }

    suspend fun clearVaultPin() {
        context.salisDataStore.edit {
            it.remove(Keys.VAULT_PIN_HASH)
            it.remove(Keys.VAULT_PIN_SALT)
        }
    }

    suspend fun setMuteSpamNotifications(mute: Boolean) {
        context.salisDataStore.edit { it[Keys.MUTE_SPAM] = mute }
    }
}
