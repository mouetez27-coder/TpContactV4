package com.example.tpcontacts

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.tpcontacts.ui.detail.DetailContactFragment
import com.example.tpcontacts.ui.list.ListeContactsFragment
import com.example.tpcontacts.ui.map.CarteContactFragment
import com.example.tpcontacts.ui.settings.ParametresFragment

/**
 * Unique Activity : elle héberge tous les fragments dans un FragmentContainerView.
 * La barre d'application donne accès à l'écran des préférences et affiche une
 * flèche de retour dès que la pile de fragments n'est plus vide.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar))

        supportFragmentManager.addOnBackStackChangedListener { updateUpButton() }

        // Le FragmentManager restaure la pile après rotation : on n'ajoute la
        // liste que lors d'une création réelle.
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ListeContactsFragment(), TAG_LISTE)
                .commit()
        }
        updateUpButton()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                supportFragmentManager.popBackStack()
                return true
            }
            R.id.action_parametres -> {
                openSettings()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun updateUpButton() {
        supportActionBar?.setDisplayHomeAsUpEnabled(supportFragmentManager.backStackEntryCount > 0)
    }

    fun openDetail(contactId: Long) {
        if (supportFragmentManager.isStateSaved) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, DetailContactFragment.newInstance(contactId))
            .addToBackStack(TAG_DETAIL)
            .commit()
    }

    fun openMap(contactId: Long) {
        if (supportFragmentManager.isStateSaved) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, CarteContactFragment.newInstance(contactId))
            .addToBackStack(TAG_CARTE)
            .commit()
    }

    private fun openSettings() {
        if (supportFragmentManager.isStateSaved) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ParametresFragment())
            .addToBackStack(TAG_PARAMETRES)
            .commit()
    }

    companion object {
        private const val TAG_LISTE = "liste_contacts"
        private const val TAG_DETAIL = "detail_contact"
        private const val TAG_CARTE = "carte_contact"
        private const val TAG_PARAMETRES = "parametres"
    }
}
