package com.example.tpcontacts.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteOpenHelper
import com.example.tpcontacts.data.ContactContract.COLUMN_EMAIL
import com.example.tpcontacts.data.ContactContract.COLUMN_ID
import com.example.tpcontacts.data.ContactContract.COLUMN_LATITUDE
import com.example.tpcontacts.data.ContactContract.COLUMN_LONGITUDE
import com.example.tpcontacts.data.ContactContract.COLUMN_NOM
import com.example.tpcontacts.data.ContactContract.COLUMN_PHOTO_URI
import com.example.tpcontacts.data.ContactContract.COLUMN_PRENOM
import com.example.tpcontacts.data.ContactContract.COLUMN_TELEPHONE
import com.example.tpcontacts.data.ContactContract.TABLE_NAME
import com.example.tpcontacts.model.Contact

/**
 * Seule classe contenant les requêtes SQL. Toutes les valeurs variables sont
 * passées par des arguments ? (selectionArgs) : aucune concaténation de saisie
 * utilisateur. Chaque Cursor est fermé avec use{}.
 */
class ContactDao(private val helper: SQLiteOpenHelper) {

    private val columns = arrayOf(
        COLUMN_ID, COLUMN_NOM, COLUMN_PRENOM, COLUMN_TELEPHONE,
        COLUMN_EMAIL, COLUMN_PHOTO_URI, COLUMN_LATITUDE, COLUMN_LONGITUDE
    )

    private val orderBy = "$COLUMN_NOM COLLATE NOCASE ASC, $COLUMN_PRENOM COLLATE NOCASE ASC"

    fun insert(contact: Contact): Long =
        helper.writableDatabase.insert(TABLE_NAME, null, contact.toValues())

    fun update(contact: Contact): Int =
        helper.writableDatabase.update(
            TABLE_NAME,
            contact.toValues(),
            "$COLUMN_ID = ?",
            arrayOf(contact.id.toString())
        )

    fun delete(id: Long): Int =
        helper.writableDatabase.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(id.toString()))

    fun getAll(): List<Contact> = query(null, null)

    fun getById(id: Long): Contact? = query("$COLUMN_ID = ?", arrayOf(id.toString())).firstOrNull()

    /** Recherche SQL paramétrée (LIKE) ; l'affichage utilise le filtre en mémoire de la V3. */
    fun search(texte: String): List<Contact> {
        val like = "%$texte%"
        return query(
            "$COLUMN_NOM COLLATE NOCASE LIKE ? OR $COLUMN_PRENOM COLLATE NOCASE LIKE ? OR $COLUMN_TELEPHONE LIKE ?",
            arrayOf(like, like, like)
        )
    }

    private fun query(selection: String?, selectionArgs: Array<String>?): List<Contact> {
        val cursor: Cursor = helper.readableDatabase.query(
            TABLE_NAME, columns, selection, selectionArgs, null, null, orderBy
        )
        return cursor.use { c ->
            val result = mutableListOf<Contact>()
            while (c.moveToNext()) result.add(c.toContact())
            result
        }
    }

    private fun Cursor.toContact() = Contact(
        id = getLong(getColumnIndexOrThrow(COLUMN_ID)),
        nom = getString(getColumnIndexOrThrow(COLUMN_NOM)),
        prenom = getString(getColumnIndexOrThrow(COLUMN_PRENOM)),
        telephone = getString(getColumnIndexOrThrow(COLUMN_TELEPHONE)),
        email = getString(getColumnIndexOrThrow(COLUMN_EMAIL)),
        photoUri = getString(getColumnIndexOrThrow(COLUMN_PHOTO_URI)),
        latitude = getDoubleOrNull(COLUMN_LATITUDE),
        longitude = getDoubleOrNull(COLUMN_LONGITUDE)
    )

    private fun Cursor.getDoubleOrNull(column: String): Double? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getDouble(index)
    }

    private fun Contact.toValues() = ContentValues().apply {
        put(COLUMN_NOM, nom)
        put(COLUMN_PRENOM, prenom)
        put(COLUMN_TELEPHONE, telephone)
        if (email == null) putNull(COLUMN_EMAIL) else put(COLUMN_EMAIL, email)
        if (photoUri == null) putNull(COLUMN_PHOTO_URI) else put(COLUMN_PHOTO_URI, photoUri)
        if (latitude == null || longitude == null) {
            putNull(COLUMN_LATITUDE)
            putNull(COLUMN_LONGITUDE)
        } else {
            put(COLUMN_LATITUDE, latitude)
            put(COLUMN_LONGITUDE, longitude)
        }
    }
}
