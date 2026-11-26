package com.example.tpcontacts

import com.example.tpcontacts.model.Contact
import com.example.tpcontacts.util.ContactFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactFilterTest {

    private val contacts = listOf(
        Contact(
            id = 1L,
            nom = "Dupont",
            prenom = "Claire",
            telephone = "0612345678",
            email = "claire.dupont@example.com",
            latitude = 48.8566,
            longitude = 2.3522
        ),
        Contact(
            id = 2L,
            nom = "Martin",
            prenom = "Thomas",
            telephone = "0711223344",
            email = "thomas.martin@example.com"
        ),
        Contact(
            id = 3L,
            nom = "Bernard",
            prenom = "Sophie",
            telephone = "0655667788",
            email = "sophie.bernard@example.com"
        ),
        Contact(
            id = 4L,
            nom = "O'Neil",
            prenom = "Nadia",
            telephone = "+216 12 345 678"
        )
    )

    @Test
    fun rechercheParNomIgnoreLaCasse() {
        val resultat = ContactFilter.filter(contacts, "DUP")
        assertEquals(listOf(1L), resultat.map { it.id })
    }

    @Test
    fun rechercheParPrenomIgnoreLaCasse() {
        val resultat = ContactFilter.filter(contacts, "thOmAs")
        assertEquals(listOf(2L), resultat.map { it.id })
    }

    @Test
    fun rechercheParTelephoneAvecEspaces() {
        val resultat = ContactFilter.filter(contacts, "06 55 66 77 88")
        assertEquals(listOf(3L), resultat.map { it.id })
    }

    @Test
    fun recherchePartielleSurLeTelephone() {
        val resultat = ContactFilter.filter(contacts, "1122")
        assertEquals(listOf(2L), resultat.map { it.id })
    }

    @Test
    fun apostropheDansLaRequeteEstTraiteeCommeDuTexte() {
        val resultat = ContactFilter.filter(contacts, "O'Neil")
        assertEquals(listOf(4L), resultat.map { it.id })
    }

    @Test
    fun requeteVideOuEspacesRetourneTousLesContacts() {
        assertEquals(contacts, ContactFilter.filter(contacts, ""))
        assertEquals(contacts, ContactFilter.filter(contacts, "   "))
    }

    @Test
    fun requeteSansResultatRetourneUneListeVide() {
        assertTrue(ContactFilter.filter(contacts, "zzz").isEmpty())
    }

    @Test
    fun contactFiltreConserveSonIdentifiantEtSesDonnees() {
        val filtered = ContactFilter.filter(contacts, "bernard")

        assertEquals(1, filtered.size)
        assertEquals(3L, filtered.single().id)
        assertEquals("Sophie", filtered.single().prenom)
    }
}
