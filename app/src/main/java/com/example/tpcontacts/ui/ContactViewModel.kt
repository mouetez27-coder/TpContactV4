package com.example.tpcontacts.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tpcontacts.data.ContactDao
import com.example.tpcontacts.data.ContactDbHelper
import com.example.tpcontacts.model.Contact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel partagé par tous les fragments de MainActivity.
 *
 * Tous les appels au DAO sont lancés dans viewModelScope sur Dispatchers.IO :
 * aucun accès à la base sur le thread principal. Le LiveData [contacts] est
 * réécrit après chaque opération, ce qui actualise immédiatement la liste.
 */
class ContactViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = ContactDao(ContactDbHelper.getInstance(application))

    private val _contacts = MutableLiveData<List<Contact>>(emptyList())
    val contacts: LiveData<List<Contact>> = _contacts

    private val _detail = MutableLiveData<Contact?>()
    val detail: LiveData<Contact?> = _detail

    private val _mapContact = MutableLiveData<Contact?>()
    val mapContact: LiveData<Contact?> = _mapContact

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            _contacts.postValue(dao.getAll())
        }
    }

    /** On efface l'ancien contact avant chaque chargement pour éviter un affichage périmé. */
    fun loadDetail(id: Long) {
        _detail.value = null
        if (id == 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            _detail.postValue(dao.getById(id))
        }
    }

    fun loadMapContact(id: Long) {
        _mapContact.value = null
        viewModelScope.launch(Dispatchers.IO) {
            _mapContact.postValue(dao.getById(id))
        }
    }

    /** Retourne l'identifiant enregistré, ou -1 en cas d'échec. */
    fun save(contact: Contact, onResult: (Long) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedId = if (contact.isNew) {
                dao.insert(contact)
            } else if (dao.update(contact) > 0) {
                contact.id
            } else {
                -1L
            }
            _contacts.postValue(dao.getAll())
            withContext(Dispatchers.Main) { onResult(savedId) }
        }
    }

    fun delete(id: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = dao.delete(id) > 0
            _contacts.postValue(dao.getAll())
            withContext(Dispatchers.Main) { onResult(ok) }
        }
    }
}
