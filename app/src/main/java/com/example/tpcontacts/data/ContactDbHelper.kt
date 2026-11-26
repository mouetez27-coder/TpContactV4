package com.example.tpcontacts.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Helper SQLite unique, construit avec le applicationContext.
 *
 * onCreate n'est appelé que si contacts.db n'existe pas : les contacts de
 * démonstration ne sont donc insérés qu'une seule fois. onUpgrade supprime et
 * recrée la table (schéma simple de ce TP, aucune donnée utilisateur à migrer).
 */
object ContactDbHelper {
    const val DATABASE_NAME = "contacts.db"
    const val DATABASE_VERSION = 1

    @Volatile
    private var instance: SQLiteOpenHelper? = null

    fun getInstance(context: Context): SQLiteOpenHelper =
        instance ?: synchronized(this) {
            instance ?: OpenHelper(context.applicationContext).also { instance = it }
        }

    private class OpenHelper(context: Context) :
        SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE ${ContactContract.TABLE_NAME} (
                    ${ContactContract.COLUMN_ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                    ${ContactContract.COLUMN_NOM} TEXT NOT NULL,
                    ${ContactContract.COLUMN_PRENOM} TEXT NOT NULL,
                    ${ContactContract.COLUMN_TELEPHONE} TEXT NOT NULL,
                    ${ContactContract.COLUMN_EMAIL} TEXT,
                    ${ContactContract.COLUMN_PHOTO_URI} TEXT,
                    ${ContactContract.COLUMN_LATITUDE} REAL,
                    ${ContactContract.COLUMN_LONGITUDE} REAL
                )
                """.trimIndent()
            )
            seedDemoContacts(db)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS ${ContactContract.TABLE_NAME}")
            onCreate(db)
        }

        /** Cinq contacts de démonstration, dont deux sans coordonnées GPS. */
        private fun seedDemoContacts(db: SQLiteDatabase) {
            val demo = listOf(
                Demo("Dupont", "Claire", "0612345678", "claire.dupont@example.com", 48.8566, 2.3522),
                Demo("Martin", "Thomas", "0711223344", "thomas.martin@example.com", 45.7640, 4.8357),
                Demo("Bernard", "Sophie", "0655667788", "sophie.bernard@example.com", null, null),
                Demo("O'Neil", "Nadia", "+216 12 345 678", "nadia.oneil@example.com", 36.8065, 10.1815),
                Demo("L'Ariana", "Paul", "0698765432", null, null, null)
            )
            demo.forEach { contact ->
                val values = ContentValues().apply {
                    put(ContactContract.COLUMN_NOM, contact.nom)
                    put(ContactContract.COLUMN_PRENOM, contact.prenom)
                    put(ContactContract.COLUMN_TELEPHONE, contact.telephone)
                    if (contact.email == null) {
                        putNull(ContactContract.COLUMN_EMAIL)
                    } else {
                        put(ContactContract.COLUMN_EMAIL, contact.email)
                    }
                    putNull(ContactContract.COLUMN_PHOTO_URI)
                    if (contact.latitude == null || contact.longitude == null) {
                        putNull(ContactContract.COLUMN_LATITUDE)
                        putNull(ContactContract.COLUMN_LONGITUDE)
                    } else {
                        put(ContactContract.COLUMN_LATITUDE, contact.latitude)
                        put(ContactContract.COLUMN_LONGITUDE, contact.longitude)
                    }
                }
                db.insert(ContactContract.TABLE_NAME, null, values)
            }
        }

        private data class Demo(
            val nom: String,
            val prenom: String,
            val telephone: String,
            val email: String?,
            val latitude: Double?,
            val longitude: Double?
        )
    }
}
