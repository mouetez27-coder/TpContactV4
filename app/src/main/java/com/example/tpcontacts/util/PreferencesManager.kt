package com.example.tpcontacts.util

import android.content.Context
import android.graphics.Color
import androidx.preference.PreferenceManager

/** Valeurs de préférences déjà converties, prêtes à être appliquées à l'interface. */
data class ListPrefs(
    val tailleSp: Float,
    val couleurTexte: Int,
    val appelDepuisListe: Boolean
)

/** Lecture centralisée des SharedPreferences : aucune conversion dans les fragments. */
class PreferencesManager(context: Context) {

    private val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)

    fun current(): ListPrefs = ListPrefs(
        tailleSp = (prefs.getString(KEY_TAILLE, DEF_TAILLE) ?: DEF_TAILLE).toFloatOrNull() ?: 16f,
        couleurTexte = parseColor(prefs.getString(KEY_COULEUR, DEF_COULEUR) ?: DEF_COULEUR),
        appelDepuisListe = prefs.getBoolean(KEY_APPEL, false)
    )

    private fun parseColor(value: String): Int = try {
        Color.parseColor(value)
    } catch (_: IllegalArgumentException) {
        Color.BLACK
    }

    companion object {
        const val KEY_TAILLE = "taille_police"
        const val KEY_COULEUR = "couleur_preferee"
        const val KEY_APPEL = "appel_depuis_liste"
        const val DEF_TAILLE = "16"
        const val DEF_COULEUR = "#000000"
    }
}
