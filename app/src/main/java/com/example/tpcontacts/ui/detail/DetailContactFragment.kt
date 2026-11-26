package com.example.tpcontacts.ui.detail

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.tpcontacts.MainActivity
import com.example.tpcontacts.R
import com.example.tpcontacts.model.Contact
import com.example.tpcontacts.ui.ContactViewModel
import com.example.tpcontacts.util.CoordinateError
import com.example.tpcontacts.util.CoordinateValidator
import com.example.tpcontacts.util.PreferencesManager
import com.example.tpcontacts.util.PhotoStore

/**
 * Fiche d'un contact identifié par son id SQLite (0 en mode création).
 * Les champs sont sauvegardés dans l'état du fragment pour survivre à une
 * rotation, même si l'enregistrement en base n'a pas encore eu lieu.
 */
class DetailContactFragment : Fragment(R.layout.fragment_detail_contact) {

    private val viewModel: ContactViewModel by activityViewModels()

    private lateinit var imgPhoto: ImageView
    private lateinit var edtNom: EditText
    private lateinit var edtPrenom: EditText
    private lateinit var edtTelephone: EditText
    private lateinit var edtEmail: EditText
    private lateinit var edtLatitude: EditText
    private lateinit var edtLongitude: EditText
    private lateinit var preferences: PreferencesManager

    private var contactId: Long = 0L
    private var currentPhotoPath: String? = null
    private var filled = false
    private var savedFields: Bundle? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        currentPhotoPath = PhotoStore.saveFromGallery(requireContext(), uri)
        if (currentPhotoPath == null) {
            Toast.makeText(requireContext(), R.string.photo_non_enregistree, Toast.LENGTH_SHORT).show()
        }
        displayPhoto()
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap == null) return@registerForActivityResult
        currentPhotoPath = PhotoStore.saveBitmap(requireContext(), bitmap)
        if (currentPhotoPath == null) {
            Toast.makeText(requireContext(), R.string.photo_non_enregistree, Toast.LENGTH_SHORT).show()
        }
        displayPhoto()
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(requireContext(), R.string.permission_camera_refusee, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactId = requireArguments().getLong(ARG_CONTACT_ID, 0L)
        savedFields = savedInstanceState
        currentPhotoPath = savedInstanceState?.getString(KEY_PHOTO_PATH)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity?.title = if (contactId == 0L) {
            getString(R.string.nouveau_contact)
        } else {
            getString(R.string.modifier_contact)
        }

        imgPhoto = view.findViewById(R.id.imgPhoto)
        edtNom = view.findViewById(R.id.edtNom)
        edtPrenom = view.findViewById(R.id.edtPrenom)
        edtTelephone = view.findViewById(R.id.edtTelephone)
        edtEmail = view.findViewById(R.id.edtEmail)
        edtLatitude = view.findViewById(R.id.edtLatitude)
        edtLongitude = view.findViewById(R.id.edtLongitude)
        preferences = PreferencesManager(requireContext())

        view.findViewById<Button>(R.id.btnRetourDetail).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<Button>(R.id.btnAnnuler).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<Button>(R.id.btnEnregistrer).setOnClickListener { saveContact() }
        view.findViewById<Button>(R.id.btnGalerie).setOnClickListener { launchGallery() }
        view.findViewById<Button>(R.id.btnCamera).setOnClickListener { launchCameraWithPermission() }
        view.findViewById<Button>(R.id.btnCall).setOnClickListener { dialCurrentNumber() }
        view.findViewById<Button>(R.id.btnMail).setOnClickListener { sendEmailToCurrentAddress() }
        view.findViewById<Button>(R.id.btnVoirCarte).setOnClickListener { openMap() }

        val btnSupprimer = view.findViewById<Button>(R.id.btnSupprimer)
        btnSupprimer.visibility = if (contactId == 0L) View.GONE else View.VISIBLE
        btnSupprimer.setOnClickListener { confirmDelete() }

        if (contactId == 0L) {
            restoreSavedFields()
            displayPhoto()
            applyPreferences()
            return
        }

        viewModel.detail.observe(viewLifecycleOwner) { contact ->
            if (contact == null || filled) return@observe
            if (contact.id != contactId) return@observe
            filled = true
            currentPhotoPath = contact.photoUri
            edtNom.setText(contact.nom)
            edtPrenom.setText(contact.prenom)
            edtTelephone.setText(contact.telephone)
            edtEmail.setText(contact.email.orEmpty())
            edtLatitude.setText(contact.latitude?.toString().orEmpty())
            edtLongitude.setText(contact.longitude?.toString().orEmpty())
            restoreSavedFields()
            displayPhoto()
            applyPreferences()
        }
        viewModel.loadDetail(contactId)
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) applyPreferences()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_PHOTO_PATH, currentPhotoPath)
        outState.putString(KEY_NOM, edtNom.text?.toString())
        outState.putString(KEY_PRENOM, edtPrenom.text?.toString())
        outState.putString(KEY_TELEPHONE, edtTelephone.text?.toString())
        outState.putString(KEY_EMAIL, edtEmail.text?.toString())
        outState.putString(KEY_LATITUDE, edtLatitude.text?.toString())
        outState.putString(KEY_LONGITUDE, edtLongitude.text?.toString())
        super.onSaveInstanceState(outState)
    }

    /** Les valeurs enregistrées dans le bundle écrasent celles lues en base. */
    private fun restoreSavedFields() {
        val state = savedFields ?: return
        state.getString(KEY_NOM)?.let { edtNom.setText(it) }
        state.getString(KEY_PRENOM)?.let { edtPrenom.setText(it) }
        state.getString(KEY_TELEPHONE)?.let { edtTelephone.setText(it) }
        state.getString(KEY_EMAIL)?.let { edtEmail.setText(it) }
        state.getString(KEY_LATITUDE)?.let { edtLatitude.setText(it) }
        state.getString(KEY_LONGITUDE)?.let { edtLongitude.setText(it) }
        savedFields = null
    }

    private fun applyPreferences() {
        val prefs = preferences.current()
        listOf(edtNom, edtPrenom, edtTelephone, edtLatitude, edtLongitude).forEach {
            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.tailleSp)
        }
        edtNom.setTextColor(prefs.couleurTexte)
        edtPrenom.setTextColor(prefs.couleurTexte)
    }

    private fun displayPhoto() {
        val photo = PhotoStore.load(currentPhotoPath)
        if (photo != null) imgPhoto.setImageBitmap(photo)
        else imgPhoto.setImageResource(R.drawable.person1)
    }

    private fun launchGallery() {
        try {
            pickImageLauncher.launch("image/*")
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.photo_non_chargee, Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchCameraWithPermission() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun launchCamera() {
        try {
            takePhotoLauncher.launch(null)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.impossible_camera, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dialCurrentNumber() {
        val telephone = edtTelephone.text.toString().trim()
        if (telephone.isEmpty()) {
            edtTelephone.error = getString(R.string.erreur_telephone)
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telephone")))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.impossible_appel, Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendEmailToCurrentAddress() {
        val email = edtEmail.text.toString().trim()
        if (email.isEmpty()) {
            edtEmail.error = getString(R.string.erreur_email)
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.aucune_application_email, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openMap() {
        if (contactId == 0L) {
            Toast.makeText(requireContext(), R.string.carte_absente, Toast.LENGTH_LONG).show()
            return
        }
        (requireActivity() as MainActivity).openMap(contactId)
    }

    private fun saveContact() {
        var valid = true
        if (edtNom.text.isBlank()) {
            edtNom.error = getString(R.string.erreur_nom)
            valid = false
        }
        if (edtPrenom.text.isBlank()) {
            edtPrenom.error = getString(R.string.erreur_prenom)
            valid = false
        }
        if (edtTelephone.text.isBlank()) {
            edtTelephone.error = getString(R.string.erreur_telephone)
            valid = false
        }

        val coordinates = CoordinateValidator.validatePair(
            edtLatitude.text.toString(),
            edtLongitude.text.toString()
        )
        coordinates.latitudeError?.let {
            edtLatitude.error = coordinateErrorMessage(it, isLatitude = true)
            valid = false
        }
        coordinates.longitudeError?.let {
            edtLongitude.error = coordinateErrorMessage(it, isLatitude = false)
            valid = false
        }
        if (!valid) return

        val contact = Contact(
            id = contactId,
            nom = edtNom.text.toString().trim(),
            prenom = edtPrenom.text.toString().trim(),
            telephone = edtTelephone.text.toString().trim(),
            email = edtEmail.text.toString().trim().ifEmpty { null },
            photoUri = currentPhotoPath,
            latitude = coordinates.latitude,
            longitude = coordinates.longitude
        )

        viewModel.save(contact) { savedId ->
            if (!isAdded) return@save
            if (savedId == -1L) {
                Toast.makeText(requireContext(), R.string.insertion_echec, Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(requireContext(), R.string.contact_enregistre, Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.titre_suppression)
            .setMessage(R.string.message_suppression)
            .setNegativeButton(R.string.annuler, null)
            .setPositiveButton(R.string.supprimer) { _, _ ->
                viewModel.delete(contactId) { ok ->
                    if (!isAdded) return@delete
                    if (ok) Toast.makeText(requireContext(), R.string.contact_supprime, Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
            }
            .show()
    }

    private fun coordinateErrorMessage(error: CoordinateError, isLatitude: Boolean): String = when (error) {
        CoordinateError.NON_NUMERIQUE -> getString(
            if (isLatitude) R.string.latitude_non_numerique else R.string.longitude_non_numerique
        )
        CoordinateError.HORS_LIMITES -> getString(
            if (isLatitude) R.string.latitude_hors_limites else R.string.longitude_hors_limites
        )
        CoordinateError.MANQUANTE -> getString(R.string.coordonnees_incompletes)
    }

    companion object {
        private const val ARG_CONTACT_ID = "contactId"
        private const val KEY_PHOTO_PATH = "photoPath"
        private const val KEY_NOM = "nom"
        private const val KEY_PRENOM = "prenom"
        private const val KEY_TELEPHONE = "telephone"
        private const val KEY_EMAIL = "email"
        private const val KEY_LATITUDE = "latitude"
        private const val KEY_LONGITUDE = "longitude"

        fun newInstance(contactId: Long): DetailContactFragment = DetailContactFragment().apply {
            arguments = Bundle().apply { putLong(ARG_CONTACT_ID, contactId) }
        }
    }
}
