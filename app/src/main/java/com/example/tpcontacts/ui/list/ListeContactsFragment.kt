package com.example.tpcontacts.ui.list

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tpcontacts.MainActivity
import com.example.tpcontacts.R
import com.example.tpcontacts.model.Contact
import com.example.tpcontacts.ui.ContactViewModel
import com.example.tpcontacts.util.ContactFilter
import com.example.tpcontacts.util.PreferencesManager
import com.google.android.material.floatingactionbutton.FloatingActionButton

/**
 * Liste des contacts chargée depuis SQLite, filtrable à la saisie.
 * Le filtre est appliqué en mémoire sur la liste déjà chargée : aucun appel
 * disque par frappe, et le ViewModel ne notifie qu'après les opérations CRUD.
 */
class ListeContactsFragment : Fragment(R.layout.fragment_liste_contacts) {

    private val viewModel: ContactViewModel by activityViewModels()

    private lateinit var adapter: ContactAdapter
    private lateinit var recyclerContacts: RecyclerView
    private lateinit var txtAucunContact: TextView
    private lateinit var edtRecherche: EditText
    private lateinit var preferences: PreferencesManager

    private var contacts: List<Contact> = emptyList()
    private var query: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity?.title = getString(R.string.app_name)

        edtRecherche = view.findViewById(R.id.edtRecherche)
        recyclerContacts = view.findViewById(R.id.recyclerContacts)
        txtAucunContact = view.findViewById(R.id.txtAucunContact)
        preferences = PreferencesManager(requireContext())

        query = savedInstanceState?.getString(KEY_QUERY).orEmpty()

        adapter = ContactAdapter(
            onContactClick = { contact -> (requireActivity() as MainActivity).openDetail(contact.id) },
            onCallClick = { contact -> dial(contact) },
            prefs = preferences.current()
        )
        recyclerContacts.layoutManager = LinearLayoutManager(requireContext())
        recyclerContacts.adapter = adapter

        viewModel.contacts.observe(viewLifecycleOwner) { liste ->
            contacts = liste
            applyFilter()
        }

        edtRecherche.setText(query)
        edtRecherche.setSelection(edtRecherche.text.length)
        edtRecherche.addTextChangedListener { editable ->
            query = editable?.toString().orEmpty()
            applyFilter()
        }

        view.findViewById<FloatingActionButton>(R.id.fabAjouter).setOnClickListener {
            (requireActivity() as MainActivity).openDetail(0L)
        }

        applyFilter()
    }

    override fun onResume() {
        super.onResume()
        // Relecture des préférences au retour de ParametresFragment.
        adapter.updatePreferences(preferences.current())
        viewModel.refresh()
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        val texteRestaure = edtRecherche.text?.toString().orEmpty()
        if (texteRestaure != query) {
            query = texteRestaure
            applyFilter()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_QUERY, query)
        super.onSaveInstanceState(outState)
    }

    private fun applyFilter() {
        val filtered = ContactFilter.filter(contacts, query)
        adapter.submitList(filtered)
        txtAucunContact.isVisible = filtered.isEmpty()
        recyclerContacts.isVisible = filtered.isNotEmpty()
    }

    private fun dial(contact: Contact) {
        if (contact.telephone.isBlank()) {
            Toast.makeText(requireContext(), R.string.numero_indisponible, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.telephone}"))
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.impossible_appel, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val KEY_QUERY = "query"
    }
}
