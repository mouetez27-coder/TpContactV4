# TPContacts V4 — Persistance SQLite, préférences utilisateur, fragments et Google Maps

Application Android de gestion de contacts écrite en Kotlin avec interfaces XML. La V4 conserve toutes les
fonctionnalités de la V3 et remplace la collection en mémoire par une base **SQLite native** (`contacts.db`).
Elle ajoute un écran de préférences dont les trois réglages sont appliqués immédiatement à la liste et à la fiche.

## Prérequis

- Android Studio avec JDK 17+ et Android SDK 37 ;
- Gradle Wrapper fourni (`gradlew.bat`) ;
- une clé API Google Maps uniquement pour afficher la carte (facultative pour compiler).

## Configuration de la clé Google Maps

La clé n’est **jamais versionnée**. Elle est lue depuis `local.properties` (ignoré par Git) puis injectée dans le
manifest via un placeholder Gradle :

```properties
# local.properties
MAPS_API_KEY=AIza...votre_cle...
```

Sans clé, l’application reste entièrement utilisable : l’écran carte affiche un message explicite à la place de la
carte. Les coordonnées sont quand même affichées.

## Build et tests

```bash
gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Résultats obtenus : build OK, **26 tests unitaires** réussis, lint sans erreur (uniquement des avertissements
hérités de ressources V3 et de conseils de mise à jour de dépendances).

## Architecture

```text
com.example.tpcontacts
├── MainActivity                         // activité unique, Toolbar + FragmentContainerView
├── model/Contact.kt                     // id: Long, champs nullable, isNew
├── data/
│   ├── ContactContract.kt               // table et noms de colonnes (constantes)
│   ├── ContactDbHelper.kt               // SQLiteOpenHelper singleton, onCreate/onUpgrade, 5 démos
│   └── ContactDao.kt                    // seul endroit où se trouve le SQL (CRUD + search)
├── ui/
│   ├── ContactViewModel.kt              // LiveData partagés, appels DAO sur Dispatchers.IO
│   ├── list/ListeContactsFragment.kt    // liste, filtre, FAB « + », bouton Appeler
│   ├── list/ContactAdapter.kt           // ListAdapter + DiffUtil, préférences appliquées
│   ├── detail/DetailContactFragment.kt  // création, lecture, modification, suppression, photo
│   ├── map/CarteContactFragment.kt      // Google Maps + marqueur
│   └── settings/ParametresFragment.kt   // PreferenceFragmentCompat
└── util/
    ├── ContactFilter.kt                 // filtrage pur et testable
    ├── CoordinateValidator.kt           // validation des coordonnées
    ├── PreferencesManager.kt            // lecture + conversion des SharedPreferences
    └── PhotoStore.kt                    // copie des photos dans filesDir/photos
```

### Navigation

`MainActivity` héberge tous les fragments dans un `FragmentContainerView`. La liste est ajoutée seulement si
`savedInstanceState == null` ; les écrans Détail, Carte et Paramètres sont ouverts avec `replace()` +
`addToBackStack()`. Le contact est toujours identifié par son `_id` SQLite (`Long`) dans un `Bundle`, jamais par
sa position dans la `RecyclerView`. La flèche de la barre d’application et le bouton système utilisent
`popBackStack()`.

### Base de données

```sql
CREATE TABLE contacts (
    _id        INTEGER PRIMARY KEY AUTOINCREMENT,
    nom        TEXT NOT NULL,
    prenom     TEXT NOT NULL,
    telephone  TEXT NOT NULL,
    email      TEXT,
    photo_uri  TEXT,
    latitude   REAL,
    longitude  REAL
);
```

- `telephone` est du `TEXT` : les numéros peuvent commencer par `0` ou `+216` et contenir des espaces.
- Une position inconnue est stockée sous forme de `NULL` dans les deux colonnes GPS.
- `ContactDbHelper.onCreate()` insère **une seule fois** 5 contacts de démonstration dont 2 sans GPS.
- `onUpgrade()` supprime et recrée la table (version 1, aucune migration de données à préserver).
- Toutes les valeurs variables passent par des `?` / `selectionArgs` ; aucun `Cursor` n’est laissé ouvert
  (`use {}`) et les colonnes sont lues avec `getColumnIndexOrThrow()`.
- `ORDER BY nom COLLATE NOCASE, prenom COLLATE NOCASE` garantit un tri insensible à la casse.
- Aucun appel SQLite sur le thread principal : `viewModelScope` + `Dispatchers.IO`, résultat publié par
  `postValue()`, callback UI transféré sur `Dispatchers.Main` avec `withContext()`.

### Filtrage

`ContactDao.search()` implémente une recherche SQL paramétrée (`LIKE`) conformément à l’énoncé. L’interface
continue d’utiliser le filtre en mémoire de la V3 (`ContactFilter`) sur la liste déjà chargée : cela évite une
requête disque à chaque frappe, conserve le comportement insensible à la casse (espaces ignorés dans le
téléphone) et reste testable sans Android. Ce choix est justifié dans le compte rendu.

### Photos

Une URI de galerie étant temporaire, `PhotoStore` copie l’image dans `filesDir/photos` et enregistre son
**chemin absolu** dans `photo_uri`. La lecture utilise `BitmapFactory` avec un `inSampleSize` pour limiter la
mémoire. Le fichier survit au redémarrage de l’application car il appartient au stockage interne privé.

### Préférences

`ParametresFragment` (`PreferenceFragmentCompat`) lit `res/xml/preferences.xml` :

| Clé | Composant | Valeurs | Défaut | Effet |
| --- | --- | --- | --- | --- |
| `taille_police` | `ListPreference` | 14 / 16 / 20 sp | 16 | nom, prénom et téléphone dans la liste et le détail |
| `couleur_preferee` | `ListPreference` | #000000, #1565C0, #2E7D32, #C62828, #6A1B9A | #000000 | nom et prénom dans la liste et le détail |
| `appel_depuis_liste` | `SwitchPreferenceCompat` | true / false | false | bouton **Appeler** affiché (`VISIBLE`) ou masqué (`GONE`) par ligne |

`PreferencesManager` centralise la lecture et renvoie des valeurs déjà converties (`ListPrefs`). Au retour de
l’écran Paramètres, `onResume()` relit les préférences et appelle `adapter.updatePreferences()` : aucun
redémarrage n’est nécessaire. Le bouton d’appel utilise `ACTION_DIAL` (aucune permission) et son clic ne
propage pas vers la fiche détaillée.

## Tests réalisés

- Premier lancement : 5 contacts démo, tri alphabétique ; deuxième lancement : toujours 5 lignes.
- Création, modification, suppression avec confirmation, puis arrêt forcé et relance : données identiques.
- Filtre avec apostrophe (`O'Neil`) et saisie de noms contenant `'`.
- Champs obligatoires vides et coordonnées hors limites : aucune écriture en base.
- Photo prise avec la caméra : fichier présent dans `filesDir/photos` et chemin conservé après relance.
- Tailles, couleurs et activation/désactivation de l’appel ; préférences conservées après relance.
- Rotation sur les paramètres et sur une fiche en cours de saisie (valeur conservée, pas de fragment dupliqué).
- Carte : message pour un contact sans GPS et message d’absence de clé pour un contact avec GPS.
- Vérification directe du fichier `contacts.db` (schéma, types, nombre de lignes, valeurs NULL).

Les captures réelles sont dans `docs/captures/10-…` à `30-…`. Le compte rendu détaillé est
`docs/COMPTE_RENDU_V4.pdf`.

## Limites d’environnement

- Aucune clé Google Maps valide n’est fournie : la capture « carte avec marqueur » ne peut pas être produite ;
  le comportement sans clé est documenté et capturé.
- Aucun compte e-mail n’est configuré sur l’émulateur : le composeur e-mail n’a pas pu être capturé.
- Le `Database Inspector` d’Android Studio n’étant pas scriptable ici, la vérification de la table est fournie
  dans `docs/verification_base_v4.txt` (requêtes SQLite réelles sur `contacts.db`).
