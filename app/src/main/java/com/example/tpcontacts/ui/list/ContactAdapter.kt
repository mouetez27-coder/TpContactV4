package com.example.tpcontacts.ui.list

import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tpcontacts.R
import com.example.tpcontacts.model.Contact
import com.example.tpcontacts.util.ListPrefs
import com.example.tpcontacts.util.PhotoStore

/**
 * Adapter RecyclerView : photo, nom, prénom et téléphone, plus un bouton
 * Appeler conditionné par la préférence. Les préférences reçues sont déjà
 * converties (sp, couleur, booléen) par PreferencesManager.
 */
class ContactAdapter(
    private val onContactClick: (Contact) -> Unit,
    private val onCallClick: (Contact) -> Unit,
    private var prefs: ListPrefs
) : ListAdapter<Contact, ContactAdapter.ContactViewHolder>(DIFF_CALLBACK) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ContactViewHolder(view, onContactClick, onCallClick)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        holder.bind(getItem(position), prefs)
    }

    /** Appelée au retour de l'écran Paramètres, sans redémarrer l'application. */
    fun updatePreferences(newPrefs: ListPrefs) {
        prefs = newPrefs
        notifyItemRangeChanged(0, itemCount)
    }

    class ContactViewHolder(
        itemView: View,
        private val onContactClick: (Contact) -> Unit,
        private val onCallClick: (Contact) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val txtNom: TextView = itemView.findViewById(R.id.txtNom)
        private val txtPrenom: TextView = itemView.findViewById(R.id.txtPrenom)
        private val txtTelephone: TextView = itemView.findViewById(R.id.txtTel)
        private val imgPhoto: ImageView = itemView.findViewById(R.id.imgPhoto)
        private val btnCall: Button = itemView.findViewById(R.id.btnCallItem)

        fun bind(contact: Contact, prefs: ListPrefs) {
            txtNom.text = contact.nom
            txtPrenom.text = contact.prenom
            txtTelephone.text = contact.telephone

            listOf(txtNom, txtPrenom, txtTelephone).forEach { view ->
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.tailleSp)
            }
            txtNom.setTextColor(prefs.couleurTexte)
            txtPrenom.setTextColor(prefs.couleurTexte)

            val photo = PhotoStore.load(contact.photoUri)
            if (photo != null) imgPhoto.setImageBitmap(photo)
            else imgPhoto.setImageResource(R.drawable.person1)

            btnCall.visibility = if (prefs.appelDepuisListe) View.VISIBLE else View.GONE
            btnCall.setOnClickListener { onCallClick(contact) }
            itemView.setOnClickListener { onContactClick(contact) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Contact>() {
            override fun areItemsTheSame(oldItem: Contact, newItem: Contact): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Contact, newItem: Contact): Boolean =
                oldItem == newItem
        }
    }
}
