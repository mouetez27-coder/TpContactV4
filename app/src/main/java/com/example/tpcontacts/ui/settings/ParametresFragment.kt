package com.example.tpcontacts.ui.settings

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import com.example.tpcontacts.R

/**
 * Écran AndroidX Preference : les trois réglages sont stockés dans les
 * SharedPreferences par PreferenceFragmentCompat lui-même.
 */
class ParametresFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        activity?.title = getString(R.string.parametres)
    }
}
