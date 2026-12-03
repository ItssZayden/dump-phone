# Prompt de reprise — SumiFlow (étapes 2 à 6)

Copie tout le bloc ci-dessous dans une nouvelle session Claude Code, ouverte à la racine de ce dépôt.

---

Tu reprends le projet **dumbphone** (ce dépôt). Lis d'abord `README.md` : il décrit les apps, les modules,
les fichiers de la carte SD et le glossaire. Réponds-moi en français.

## Le projet

Un Galaxy S4 mini (GT-I9195, **Android 4.4.2, API 19**, wifi seulement) transformé en téléphone minimaliste
pour lire et écouter. Deux apps Android écrites à la main, sans AndroidX :

- **Accueil** (`launcher`) : écran d'accueil (citation, apps épinglées, carte « en cours de lecture »).
- **Onde** (`player`) : onglet **Lecture** = SumiFlow (Livres | Manga | Journal) ; onglet **Écoute** = livres audio,
  podcasts, musique.

Modules : `core` (Java pur, toute la logique, testée), `ui` (look partagé), `journal`, `sumiflow` (la liseuse),
`launcher`, `player`.

**SumiFlow** remplace KOReader : EPUB rendus par le moteur web du système (colonnes = pages, script
`sumiflow/src/main/assets/sumiflow/pager.js`), manga en CBZ ou dossiers d'images (pages de droite à gauche ou
défilement vertical, choisi par série).

## Le plan SumiFlow (validé avec moi)

1. ✅ Bibliothèque, lecture EPUB avec réglages et bas de page, positions, stats pour le journal, manga.
2. ✅ Césure française, sommaire, signets, recherche — **reste le passage qualité (voir plus bas)**.
3. Surlignages et notes, plus reprise des surlignages de KOReader.
4. Dictionnaire hors ligne : appui long sur un mot (format StarDict). **Demande-moi avant de télécharger un
   dictionnaire** : donne le nom du fichier, la source et la taille.
5. PDF : Android 4.4 n'a pas `PdfRenderer` (API 21). Compare pdf.js (licence simple, lent) et MuPDF (rapide,
   licence AGPL), mesure sur le téléphone, puis propose-moi un choix.
6. Masquer KOReader une fois que SumiFlow couvre ce que j'utilise. L'accueil épingle KOReader aujourd'hui :
   épingle Onde à sa place. Voir `core/.../launcher/FirstRun` (liste `REPLACED`) et `Store.hideReplacedOnce`.

Une étape à la fois : tests, vérification sur le téléphone, puis mon accord avant l'étape suivante.

### Ce qui reste de l'étape 2

- `BookActivity.showFound` a 3 branches (if/else plus le pluriel « résultat(s) ») : sors le pluriel dans une
  fonction.
- Lance crapper, dryer et mutator (commandes plus bas) et corrige ce qui dépasse.
- Mets le README à jour : césure (motifs `sumiflow/src/main/assets/sumiflow/hyph/French.pattern`, adaptation
  KOReader des motifs TeX hyph-fr, 2 lettres avant la coupure et 3 après), sommaire (NCX puis nav EPUB 3),
  signets (préférences `marks:<fichier>`), recherche (sans accents ni majuscules ; la page reçoit le rang du
  résultat dans le chapitre).

### Étape 3, ce que j'en sais

KOReader garde les surlignages dans `Books/<Titre>.sdr/metadata.epub.lua`, table `annotations` : champs
`text`, `chapter`, `datetime`, `color`, `pos0`/`pos1` (XPointer de crengine, inutilisables ici). Retrouve-les
par leur texte dans le chapitre. J'en ai un dans Sherlock Holmes (« exergue », Préface).

### Problèmes connus

- Après un changement de taille de texte, on peut reculer d'une ou deux pages (la position est une part du
  chapitre).
- Une fois, une série de manga s'est rouverte en mode pages alors qu'elle était en vertical ; pas reproduit.
- Le zoom par double tap sur une page de manga n'a pas pu être testé par adb : demande-moi de l'essayer.
- Une série de test, `Manga/Exemple SumiFlow`, est sur le téléphone. Demande-moi avant de la supprimer.

## Règles de travail (obligatoires)

- **Karpathy** : réfléchir avant de coder, solution la plus simple, changements chirurgicaux, objectifs
  vérifiables.
- **ub-mode** : TDD dans `core` (le test qui échoue d'abord), puis :
  - `crapper` : chaque fonction touchée sous CRAP 10. Le code Android n'a pas de couverture, donc garde ses
    fonctions à 2 branches au plus.
  - `dryer` : aucun doublon de score 0,8 ou plus dans le code touché.
  - `mutator` : tue les mutants survivants ou explique pourquoi ils sont équivalents.
- **Ne commit et ne push que si je le demande.** Ne commit jamais `fond-ecran.png`.
- Contraintes Android 4.4 :
  - pas d'AndroidX ; écrans construits en code ;
  - pas de `String.join` ni des types `java.util.function` ;
  - `Canvas.drawRoundRect` seulement avec `RectF` ;
  - `MediaPlayer` ne change pas la vitesse (Onde passe par Sonic pour ça).

## Construire et tester

- JDK 17 et SDK Android (plateforme 36.1, build-tools 36.1.0). `gradle.properties` contient
  `org.gradle.java.home=C:/Users/QCH/.jdks/temurin-17.0.17` : **adapte ce chemin à ce poste** (ou retire la
  ligne et règle `JAVA_HOME` sur un JDK 17).
- Tests : `.\gradlew.bat :core:test --offline`. APK : `.\gradlew.bat assembleDebug`.
- Qualité, depuis la racine :
  - `crapper --use-existing-coverage core`
  - `crapper --no-coverage launcher journal sumiflow/src/main/java player/src/main/java/ch ui`
  - `dryer launcher journal sumiflow/src/main/java player/src/main/java/ch ui core/src/main`
  - `mutator --use-existing-coverage --test-command ".\gradlew.bat :core:test -q --offline" --max-workers 1 core`

  Ces outils viennent de `~/.claude/tools` sur mon autre poste : s'ils manquent ici, dis-le-moi. Le mutator
  a besoin du mode développeur de Windows (liens symboliques). **Ne lance jamais de build pendant le
  mutator** : ils partagent le dossier de build.
  `player/src/main/java/sonic/Sonic.java` (bibliothèque Apache 2.0) est exclu des outils.
- Téléphone : adb est dans `%LOCALAPPDATA%\Android\platform-tools\adb.exe` sur mon poste.
  - Installe `player` avant `launcher` : la permission entre les apps est déclarée par Onde.
  - Après une réinstallation, Android peut redemander l'écran d'accueil : choisis « Accueil » puis
    « Toujours ».
  - Vérifie que l'écran est allumé (`dumpsys power`, `mWakefulness`) avant d'appuyer sur la touche marche :
    sinon tu l'éteins.
  - J'utilise souvent ce téléphone : si l'écran change tout seul, arrête-toi et attends.
  - Si tes tests déplacent ma page dans un livre, remets-la où elle était.
- Dans Git Bash, les heredocs perdent parfois les barres obliques inverses (backslashes) : pour du Java avec des expressions régulières ou des
  `\n`, utilise l'outil d'écriture de fichiers plutôt que `cat <<EOF`.

Commence par l'étape 2 (passage qualité et README), montre-moi le résultat, puis demande-moi si on passe à
l'étape 3.
