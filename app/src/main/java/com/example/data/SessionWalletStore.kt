package com.example.data

import android.content.Context
import com.example.domain.SessionWalletSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, strictly offline persistence for Poké Dollars, Poké Mart bag quantities,
 * and the Active Session Strip expanded state. Avoids Room schema churn so v14 saves stay intact.
 */
class SessionWalletStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<SessionWalletSnapshot> = _state.asStateFlow()

    private fun readSnapshot(): SessionWalletSnapshot {
        val dollars = prefs.getInt(KEY_DOLLARS, SessionWalletSnapshot.DEFAULT_STARTING_DOLLARS)
            .coerceIn(0, SessionWalletSnapshot.MAX_DOLLARS)
        val rawBag = prefs.getString(KEY_BAG, "").orEmpty()
        val bag = HashMap<String, Int>()
        if (rawBag.isNotBlank()) {
            rawBag.split(';').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx)
                    val v = pair.substring(idx + 1).toIntOrNull() ?: 0
                    if (v > 0) bag[k] = v.coerceAtMost(SessionWalletSnapshot.MAX_ITEM_STACK)
                }
            }
        }
        val expanded = prefs.getBoolean(KEY_STRIP_EXPANDED, true)
        return SessionWalletSnapshot(
            pokeDollars = dollars,
            bagCounts = bag,
            sessionStripExpanded = expanded
        )
    }

    private fun persist(snapshot: SessionWalletSnapshot) {
        val serializedBag = snapshot.bagCounts.entries
            .filter { it.value > 0 }
            .joinToString(";") { "${it.key}=${it.value}" }
        prefs.edit()
            .putInt(KEY_DOLLARS, snapshot.pokeDollars)
            .putString(KEY_BAG, serializedBag)
            .putBoolean(KEY_STRIP_EXPANDED, snapshot.sessionStripExpanded)
            .apply()
        _state.value = snapshot
    }

    fun earnDollars(amount: Int): Int {
        val next = SessionWalletSnapshot.earn(_state.value, amount)
        val delta = next.pokeDollars - _state.value.pokeDollars
        if (delta > 0) persist(next)
        return delta
    }

    fun purchaseItem(itemName: String, price: Int): Boolean {
        val next = SessionWalletSnapshot.spendAndAddItem(_state.value, itemName, price) ?: return false
        persist(next)
        return true
    }

    fun consumeItem(itemName: String): Boolean {
        val next = SessionWalletSnapshot.consumeItem(_state.value, itemName) ?: return false
        persist(next)
        return true
    }

    fun setStripExpanded(expanded: Boolean) {
        val next = _state.value.copy(sessionStripExpanded = expanded)
        persist(next)
    }

    companion object {
        private const val PREFS_NAME = "dextactics_session_wallet"
        private const val KEY_DOLLARS = "poke_dollars"
        private const val KEY_BAG = "bag_items"
        private const val KEY_STRIP_EXPANDED = "session_strip_expanded"
    }
}
