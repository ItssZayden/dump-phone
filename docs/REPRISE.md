# Prompt de reprise — dumbphone (SumiFlow, bibliothèque, Apprendre faits ; mutants restants)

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
`sumiflow/src/main/assets/sumiflow/pager.js`), PDF dessinés par MuPDF 1.19.0, manga en CBZ ou dossiers
d'images (pages de droite à gauche ou défilement vertical, choisi par série).

## Le plan SumiFlow (validé avec moi)

1. ✅ Bibliothèque, lecture EPUB avec réglages et bas de page, positions, stats pour le journal, manga.
2. ✅ Césure française, sommaire, signets, recherche, README.
3. ✅ Surlignages et notes, plus reprise des surlignages de KOReader.
4. ✅ Dictionnaire hors ligne (StarDict, dossier `Dictionnaires/`) : appui long sur un mot.
5. ✅ PDF avec MuPDF 1.19.0 (la dernière version pour Android 4.4 ; licence AGPL), marges coupées.
6. ✅ KOReader masqué une fois, son épingle passe à Onde (`FirstRun.ondeForKoreader`, réglage
   `koreaderReplaced` du lanceur).

Fait ensuite, le 4 décembre 2026, sur la même branche `sumiflow/etape-2-qualite` (PR ItssZayden/dump-phone#1
vers `main`, pas fusionnée) :

- PDF : sommaire, zoom net, « Ouverture… ». Taille de texte : plus de recul (ancrage sur le premier caractère).
- Licence AGPL-3.0 (`LICENSE`).
- Onde : bibliothèque classée (en cours en haut ; groupes par état, auteur, collection) pour les livres et les
  livres audio.
- Accueil : ligne de lecture (flamme de série, minutes du jour contre l'objectif).
- **Apprendre** (module `learn`, glissement vers la gauche depuis l'accueil, à la place de Notes, qui est
  retirée) : paquets de cartes à répétition espacée, leçons de langue (cours `Apprendre/Langues/` : Anglais,
  Espagnol, Roumain, faits depuis Tatoeba), jeu (points, niveaux, objectif du jour, série, gels).
- Surlignages copiés dans `Books/Notes/<fichier du livre>.md`.

Le dernier commit (e6010c3, export des surlignages) n'est peut-être pas poussé : vérifie avec `git status`.

### Ce qui reste

- **Mutants** : mutator pas fini. Le 4 décembre 2026 au soir :
  - Tous tués : `Pins`, `FirstRun`, `DictionaryPage`, `DictionaryWord`, `PageFit`, `Highlight`, `PdfPosition`,
    `BookPosition` (les deux derniers confirmés avec `tools/mutation`).
  - Tests ajoutés pour tous les survivants de `PageCrop`, `Highlights`, `KoreaderSidecar`, `DictData` et `WordList`
    (21 tués par des tests, 1 retiré par une ligne de code ; `WordList.java:98` est jugé équivalent). PAS encore
    confirmé par un passage de mutator : relance `dict` et `reader`.
  - `StarDict` et `Dictionaries` : tests renforcés, à confirmer.
  - Pas encore passé, le code neuf : `core/shelf`, `core/learn`, `core/journal/HomeStats`,
    `core/reader/HighlightsExport`, `LayoutAnchor`, `PdfOutline`.
  - crapper et dryer ne sont pas repassés sur les changements du 4 décembre au soir : relance-les d'abord.
  - **Comment lancer mutator vite** (environ 4 s par mutant, 4 à la fois) : voir `tools/mutation/run.sh`. Depuis la
    racine du dépôt, avec `JAVA_HOME`, `MUT_WORK` (dossier sur un disque qui n'est pas en exFAT) et `MUTATOR`
    (chemin de mutator.exe) :
    `bash tools/mutation/prep.sh` (après chaque changement de core), puis
    `bash tools/mutation/run.sh dict:DictData.java,WordList.java,StarDict.java,Dictionaries.java reader:PageCrop.java,Highlights.java,KoreaderSidecar.java`.
    Le journal complet est dans `$MUT_WORK/last.log`.
- **Pas testé sur le téléphone** : dans Apprendre, créer ou supprimer un paquet, modifier une carte, changer
  l'objectif, la série sur plusieurs jours et les gels, les cours d'anglais et d'espagnol ; dans Onde, ouvrir un
  livre depuis une ligne courte de la bibliothèque et le classement par collection avec de vrais sous-dossiers.
- **Idées laissées** : champ de recherche dans la bibliothèque ; écoute des phrases (synthèse vocale, pas de
  voix roumaine sur Android 4.4) ; montrer aussi la série des cartes sur l'accueil.
- **Fusion** : la branche n'est pas encore fusionnée dans `main`. Demande-moi avant.
- **Plus tard, si je le veux** : désinstaller KOReader. Le journal lit encore ses statistiques
  (`koreader/settings/statistics.sqlite3`) et SumiFlow reprend une fois ses positions et surlignages
  (`*.sdr/metadata.*.lua`) : garde ces fichiers.

### Ce qu'il faut savoir des étapes 3 à 6

- Surlignages : gardés dans les préférences de SumiFlow (`notes:<fichier>`). Ceux de KOReader sont repris une
  seule fois, à la première ouverture du livre dans SumiFlow (`koreader-notes:<fichier>`).
- Dictionnaires : trois, copiés depuis KOReader dans `/sdcard/Dictionnaires/` (Académie française 8e,
  Wiktionnaire français-anglais, reader.dict FR). L'index est construit en arrière-plan à l'ouverture d'un
  livre (6 à 7 s la première fois) et gardé dans le cache de l'app ; une recherche prend environ 0,1 s.
- PDF : à la première ouverture, sept pages servent à trouver les marges (environ 2 s sur un scan) ; la coupe
  est gardée par fichier (`crop:<chemin>|<date>`). Page texte environ 0,1 s, page scannée 0,3 à 1 s ; la page
  suivante est dessinée à l'avance.
- Deux PDF libres de test sont dans `Books/` : `Pro Git (fr).pdf` (CC BY-NC-SA 3.0) et
  `Voltaire - Oeuvres completes 23 (1877).pdf` (domaine public, scan). Demande-moi avant de les supprimer.
- Le dépôt n'a pas de fichier de licence. Avec MuPDF (AGPL), une app distribuée doit garder son code public
  sous une licence compatible.

### Problèmes connus

- Après un changement de taille de texte, on peut reculer d'une ou deux pages (la position est une part du
  chapitre).
- Une fois, une série de manga s'est rouverte en mode pages alors qu'elle était en vertical ; pas reproduit.
- Le zoom par double tap (manga et PDF) n'a pas pu être testé par adb : demande-moi de l'essayer. Sur un PDF,
  il agrandit l'image de la page : le texte zoomé est un peu flou.
- La reprise des surlignages de KOReader n'a pas été testée sur le téléphone (Sherlock Holmes en a un) :
  ouvrir le livre dans SumiFlow lui fait garder sa propre position. Demande-moi avant.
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
  ligne et règle `JAVA_HOME` sur un JDK 17). Sur le poste `chaique`, le JDK est
  `C:\Users\chaique\.jdks\jdk-17.0.21.1+2` et Git demande `-c safe.directory=D:/dev/dump-phone`.
- MuPDF vient du dépôt Maven d'Artifex (`maven.ghostscript.com`, déclaré dans `settings.gradle`) : le premier
  build a besoin d'Internet.
- Tests : `.\gradlew.bat :core:test --offline`. APK : `.\gradlew.bat assembleDebug`.
- Qualité, depuis la racine :
  - `crapper --use-existing-coverage core`
  - `crapper --no-coverage launcher journal sumiflow/src/main/java player/src/main/java/ch ui`
  - `dryer launcher journal sumiflow/src/main/java player/src/main/java/ch ui core/src/main`
  - `mutator --use-existing-coverage --test-command ".\gradlew.bat :core:test -q --offline" --max-workers 1 core`

  Ces outils viennent de `~/.claude/tools` sur mon autre poste. Sur le poste `chaique`, ils sont installés
  depuis github.com/unclebob (crapper, dryer, mutator) dans `~/.claude/tools/unclebob/.venv/Scripts` ; lance-les
  avec `PYTHONUTF8=1`. Mutator sur ce poste :
  - le disque D: est en exFAT (pas de liens symboliques) : travaille sur une copie du projet sur C: ;
  - `runner.py` de mutator est corrigé à la main pour Windows (`taskkill` au lieu de `os.killpg`) ;
  - n'utilise pas Gradle comme commande de test (50 s par mutant, fichiers verrouillés) : compile avec `javac`
    et lance JUnit depuis le dossier `core` (5 s par mutant) ; script d'exemple : `scratchpad\mut\mutest.sh` ;
  - remets une copie du `jacoco.xml` complet avant chaque fichier : un test ciblé l'écrase ;
  - après un arrêt, cherche les `java.exe` restés en vie (un mutant en boucle infinie a tourné 2 heures). Le mutator
  a besoin du mode développeur de Windows (liens symboliques). **Ne lance jamais de build pendant le
  mutator** : ils partagent le dossier de build.
  `player/src/main/java/sonic/Sonic.java` (bibliothèque Apache 2.0) est exclu des outils.
- Téléphone : adb est dans `%LOCALAPPDATA%\Android\platform-tools\adb.exe` sur mon poste
  (`%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` sur le poste `chaique`). Dans Git Bash, mets
  `MSYS_NO_PATHCONV=1` pour les chemins `/sdcard`. `run-as` ne marche pas sur ce téléphone.
  - Installe `player` avant `launcher` : la permission entre les apps est déclarée par Onde.
  - Après une réinstallation, Android peut redemander l'écran d'accueil : choisis « Accueil » puis
    « Toujours ».
  - Vérifie que l'écran est allumé (`dumpsys power`, `mWakefulness`) avant d'appuyer sur la touche marche :
    sinon tu l'éteins.
  - J'utilise souvent ce téléphone : si l'écran change tout seul, arrête-toi et attends.
  - Si tes tests déplacent ma page dans un livre, remets-la où elle était.
  - Après une session de test, demande-moi avant de remettre le téléphone en état : `pm clear` d'Onde
    (`ch.dumbphone.player`) et `.dumbphone/lecture.log` ramené à ses lignes d'avant (garde-en une copie avant
    de tester).
- Dans Git Bash, les heredocs perdent parfois les barres obliques inverses (backslashes) : pour du Java avec des expressions régulières ou des
  `\n`, utilise l'outil d'écriture de fichiers plutôt que `cat <<EOF`.

Commence par finir les mutants (voir « Ce qui reste »), montre-moi le résultat, puis demande-moi la suite.
