package com.example.tpcontacts.model

/**
 * Modèle d'un contact.
 *
 * [id] vaut 0 tant que le contact n'est pas enregistré : la valeur est alors
 * attribuée par SQLite (_id) et devient l'identifiant stable utilisé partout
 * (Bundle, ViewModel, adapter). La position d'une ligne n'est jamais utilisée.
 */
data class Contact(
    val id: Long = 0L,
    val nom: String = "",
    val prenom: String = "",
    val telephone: String = "",
    val email: String? = null,
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val nomComplet: String
        get() = "$prenom $nom".trim()

    val isNew: Boolean
        get() = id == 0L

    fun hasValidCoordinates(): Boolean {
        val lat = latitude ?: return false
        val lon = longitude ?: return false
        return lat in -90.0..90.0 && lon in -180.0..180.0
    }
}
