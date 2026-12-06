# Prompt de reprise — dumbphone (SumiFlow, bibliothèque, Apprendre faits ; mutants restants)

Copie tout le bloc ci-dessous dans une nouvelle session Claude Code, ouverte à la racine de ce dépôt.

---

Tu reprends le projet **dumbphone** (ce dépôt). Lis d'abord `README.md` : il décrit les apps, les modules,
les fichiers de la carte SD et le glossaire. Réponds-moi en français.

## Le projet

Un Galaxy S4 mini (GT-I9195, **Android 4.4.2, API 19**, wifi seulement) transformé en téléphone minimaliste
pour lire et écouter. Deux apps Android écrites à la main, sans AndroidX :

- **Accueil** (`launcher`) : écran d'accueil (citation, apps épinglées, carte « en cours de lecture »).
- **Onde** (`player`) : onglet **Lecture** = SumiFlow (Livres | Manga) ; onglet **Écoute** = livres audio,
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

- **Mutants** : faits le 5 décembre 2026. Tout `core` touché par la branche est passé à mutator ; tous les
  mutants sont tués sauf deux, jugés équivalents (aucun test ne peut les distinguer) :
  - `WordList.java:98` (`zeroAt(bytes, 0)` -> `1`) : ne change rien qu'avec un mot vide en début de page, et la
    recherche choisit alors la même page ;
  - `CourseBuilder.java:142` (le compte d'un mot commence à 1 -> 0) : tous les comptes glissent de 1, l'ordre des
    phrases ne change pas.
  - crapper (tout sous 10) et dryer (pas de doublon) sont propres. 481 tests dans `core`.
  - Pour relancer mutator vite (environ 4 s par mutant, 4 à la fois) : depuis la racine du dépôt, avec
    `JAVA_HOME`, `MUT_WORK` (dossier sur un disque qui n'est pas en exFAT) et `MUTATOR` (chemin de mutator.exe) :
    `bash tools/mutation/prep.sh` (après chaque changement de core), puis par exemple
    `bash tools/mutation/run.sh dict:WordList.java learn:Lesson.java,Schedule.java`.
    Le journal complet est dans `$MUT_WORK/last.log`.
- **Tests sur le téléphone** : faits le 5 décembre 2026. Apprendre : cours d'anglais et d'espagnol, paquet
  créé, carte modifiée, révision, paquet supprimé, objectif changé, gels sur deux jours manqués (avec un faux
  `progres.tsv`). Onde : collections avec sous-dossier (copie de test, supprimée ensuite), livre ouvert depuis une
  ligne courte. Deux défauts trouvés et corrigés : « 1 cartes » dans un paquet, et la flamme qui ne s'allumait pas
  quand on baisse l'objectif sous les cartes du jour.
  Pas testé : la vraie série sur plusieurs jours de calendrier (seulement simulée), un cours fini.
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
- Les deux PDF de test (`Pro Git (fr).pdf`, `Voltaire - Oeuvres completes 23 (1877).pdf`) sont supprimés du
  téléphone (6 décembre 2026, avec mon accord).
- Le dépôt n'a pas de fichier de licence. Avec MuPDF (AGPL), une app distribuée doit garder son code public
  sous une licence compatible.

### Problèmes connus

- Une fois, une série de manga s'est rouverte en mode pages alors qu'elle était en vertical : cause probable,
  la désinstallation au changement de PC (voir l'étape 14) ; les réglages ont maintenant une copie sur la carte SD.
- Testé le 6 décembre 2026 : après un changement de taille du texte (+2 puis −2), la page garde les mêmes
  premiers mots ; le zoom par double toucher marche sur un manga et sur un PDF (testé par `sendevent` sur
  `/dev/input/event1`, car `input tap` est trop lent pour un double toucher) ; le surlignage de KOReader de
  Sherlock Holmes (« exergue ») est repris dans `Books/Notes/`.
- La série de test `Manga/Exemple SumiFlow` est supprimée du téléphone (6 décembre 2026, avec mon accord) ;
  le dossier `Manga` est vide.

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

## Travail en cours (5 décembre 2026) : grande demande en 5 étapes

Une étape à la fois. Après chaque étape : tests, vérification sur le téléphone, puis l'accord de l'utilisateur.

1. **Bibliothèque : fait, pas commité.** La partie « En cours » du haut (qu'on ne pouvait pas replier) est enlevée. Chaque livre
   d'un groupe ouvert est une carte avec sa barre de progression (couleur du thème) et son pourcentage. Le groupe « En cours » est
   ouvert par défaut, les livres ouverts en dernier en premier. Vérifié sur le téléphone (livres et livres audio).
2. **Apprendre : fait, pas commité.** Deux onglets sous la carte du jeu : « Langues » (chaque cours avec sa leçon et sa barre de
   progression) et « Cartes » (les paquets). L'onglet choisi est gardé tant que le lanceur vit. Un paquet a trois façons de jouer :
   « Réviser » (répétition espacée), « Choix multiple » (`QuizActivity`, core `Choice` : 10 questions au plus, 4 réponses, une
   erreur revient à la fin) et « Associer » (`MatchActivity`, core `Match` : 6 paires au plus). Les deux jeux ne changent pas
   quand les cartes reviennent ; chaque bonne réponse compte pour le jour comme une carte connue (`LearnStore.knew`). Mise en page
   commune dans `Screen`. Vérifié sur le téléphone avec un paquet de test « Essai ».
3. **Gamification commune : fait, pas commité.** `LearnProgress` garde aussi les minutes lues par jour (lignes `lu` dans
   `Apprendre/.suivi/progres.tsv`). `read(secondes par jour, objectif)` ne compte que les minutes nouvelles (10 points par minute,
   comme une carte « Bien ») ; le jour est atteint par la lecture OU par les cartes. `LearnStore.game(context)` lit le journal
   (`JournalSummary.secondsPerDay`), puis `settled` (dans cet ordre, pour ne pas geler un jour lu), et garde le résultat. L'accueil
   (`StreakLine` + `HomeStats`) et la carte du jeu d'Apprendre l'utilisent. Le module `learn` dépend maintenant de `journal`.
   Reste : la page Journal d'Onde montre encore l'ancienne série (un jour avec de la lecture) ; l'étape 4 la remplacera.
4. **Écran Statistiques : fait, pas commité.** `learn/StatsActivity`, ouvert quand on touche la ligne de la série sur l'accueil.
   Il montre : la carte du jeu (`GameCard`, partagée avec Apprendre ; toucher la ligne lecture ou cartes change cet objectif),
   les records (core `Records` : meilleure série `LearnProgress.best()`, points, cartes connues, lecture en tout
   `JournalSummary.totalSeconds`), les 7 derniers jours et les livres (`journal/ReadingSections`, qui remplace `JournalPage`),
   puis les cours de langue (`Courses`, partagé avec Apprendre). L'onglet « Journal » d'Onde est enlevé, ainsi que l'ancienne
   série de lecture (`streakDays`, `WeekBars.streakText`) et `RingView`. Onde ne dépend plus du module `journal`.
   À voir à l'étape 5 : Sherlock Holmes apparaît deux fois dans les livres (une fois par KOReader, une fois par SumiFlow).
5. **KOReader : comparaison faite (5 décembre 2026, copie de Candide, effacée).** Ce que KOReader fait et SumiFlow pas encore :
   - A. notes de bas de page dans la page, liens suivis (dans SumiFlow, toucher [2] ouvre le menu), retour à la position
     d'avant (après un lien, le sommaire ou une recherche) ;
   - B. aller à une page ou à un pourcentage, barre pour parcourir le livre ;
   - C. barre d'état : page x / y du livre, heure, batterie, temps restant dans le chapitre et le livre, toucher pour changer ;
     barre de progression avec les marques des chapitres ;
   - D. mise en page fine : espace entre les mots (SumiFlow laisse de grands trous en texte justifié), graisse de la police,
     plus de pas pour l'interligne, les marges (haut et bas aussi) et la taille ;
   - E. reprise précise de la position de KOReader (SumiFlow ne lit que le pourcentage, pas `last_xpointer`) ;
   - F. « Ajouter au vocabulaire » depuis le dictionnaire (ici : vers un paquet d'Apprendre) ; Wikipédia, traduction ;
   - G. mode nuit et luminosité dans la liseuse ; rotation ; défilement continu ; page suivante automatique ; minuteur ;
   - H. bogue des statistiques : un livre lu dans KOReader et dans SumiFlow apparaît deux fois (Sherlock Holmes).

6. **A, H et D : faits, pas commités (5 décembre 2026), vérifiés sur le téléphone avec Épictète.**
   - H : `ReadingJournal` fait une seule ligne par livre quand le titre et les auteurs sont les mêmes (sans tenir compte des
     majuscules et des espaces) : le temps des deux liseuses s'additionne, le progrès est celui de la dernière lecture.
   - A : un toucher demande d'abord à la page s'il y a un lien sous le doigt (`sumiLinkAt` dans `pager.js`, avec 12 px de
     marge autour du doigt). `BookLink` (core) trouve le chapitre et l'ancre. Un appel de note (« 12 », « [3] », « * », ou
     `epub:type="noteref"`) ouvre la note dans une fenêtre (« Aller à la note » / « Fermer ») ; le texte vient de la page ou
     d'un autre fichier du livre (lu par `XMLHttpRequest`). Les autres liens changent de page. `Trail` (core) garde les
     20 dernières pages quittées (lien, sommaire, recherche, signet, surlignage) : la touche Retour y revient, et le menu
     montre « ‹ Retour à la page quittée ». Les notes s'ouvrent dans une fenêtre, pas en bas de la page comme dans ce
     KOReader.
   - D : réglage « Alignement : Justifié / À gauche » (5e champ de `ReaderSettings.encode`, les anciens réglages restent
     justifiés). « À gauche » met aussi `html body` à gauche, car beaucoup de livres justifient tout le `body`. La césure
     française commence à 5 lettres (avant : 6).
   - D, suite (5 décembre 2026, soir) : plus de pas pour la taille (12 à 32 px), l'interligne (1,2 à 2) et les marges
     des côtés (4 à 44 px) ; nouvelles marges en haut et en bas (0 à 36 px) et « Graisse » (normale, +1 à +3 : un
     contour de la couleur des lettres, `-webkit-text-stroke`). Dans le menu, ces quatre réglages ouvrent une liste.
     `ReaderSettings.encode` commence par `v2` ; les réglages gardés avant gardent les mêmes valeurs (chaque ancien
     pas est dans les nouvelles listes, haut et bas = côtés) : vérifié au pixel près sur le téléphone. Pas fait :
     l'espace entre les mots (le navigateur d'Android 4.4 ne sait pas limiter l'étirement des espaces comme
     KOReader ; la césure aide).

7. **B et C : faits, pas commités (5 décembre 2026), vérifiés sur le téléphone avec Épictète.**
   - B : « Aller à… » dans le menu (première ligne, entre Sommaire et Chercher) : un curseur sur tout le livre, qui
     nomme le pourcentage et le chapitre, ou un champ « Page (1 à n) ou 42 % ». `GoTo.where` (core) choisit la place ;
     le saut se défait avec Retour.
   - C : barre sous la page, en trois parties : à gauche la place, au milieu l'heure et la batterie, à droite ce qui
     reste. Un toucher sur la barre passe au mode suivant (gardé dans les réglages, clé `status`) : « 42 % » et
     « Chapitre : n p. » ; « p. x / y » et le temps du chapitre ; « p. x / y » et le temps du livre. La barre de
     progression a une marque au début de chaque chapitre (`BookPosition.marks`, pas de marque au-delà de 50 chapitres).
   - Les pages du livre sont estimées (`BookPages`) : les chapitres déjà mis en page gardent leur vrai nombre de pages,
     les autres sont estimés selon leur texte (`HtmlText.letters`, compté en arrière-plan à l'ouverture), à la moyenne
     des chapitres vus. Le total change donc un peu au fil de la lecture ; il est remis à zéro quand la taille, les
     marges, etc. changent. Le temps restant vient du temps moyen par page de ce livre dans `lecture.log`
     (`ReadingSpeed`, 45 s par page avant toute lecture).

8. **E et G : faits, pas commités (5 décembre 2026), vérifiés sur le téléphone avec L'Île au trésor.**
   - E : `Resume.choose` (core) choisit la place à l'ouverture : celle de SumiFlow ou celle de KOReader, la plus récente
     (heure gardée avec la position, clé `time:<livre>`, contre la date du fichier `.sdr/metadata.epub.lua`). Une
     position SumiFlow sans heure (gardée avant ce changement) gagne toujours. KOReader donne son `last_xpointer`
     (`/body/DocFragment[n]/body/…/text()[k].offset`) : SumiFlow ouvre le chapitre n et l'ancre `sumi-xp-<chemin>`, que
     `pager.js` suit pas à pas (les textes faits seulement d'espaces ne comptent pas, comme dans KOReader ; les césures
     ajoutées par SumiFlow non plus). Si le chemin ne mène nulle part, le dernier élément trouvé répond, sinon la part du
     chapitre selon `percent_finished`.
   - Chaque chargement de chapitre a maintenant `?v=n` dans son adresse (le serveur l'ignore) : sans cela, une adresse
     qui ne change qu'après `#` ne refait pas la mise en page (le premier changement de style après une ancre ne se
     voyait pas).
   - G : `Comfort` (core, clé `comfort`) : « Nuit » (page noire, lettres grises, barre du bas aussi ; le menu garde le
     thème), « Lumière » (auto, 5 à 100 %, pour cette fenêtre seulement), « Page auto » (non, 15 à 120 s ; chaque page
     tournée relance l'attente ; elle s'arrête derrière une fenêtre de dialogue jusqu'à la page suivante tournée à la
     main), « Paysage » (l'écran est refait couché). « Minuteur » (non, 10 à 60 min) vaut pour cette lecture seulement :
     à la fin, une fenêtre le dit et la page auto s'arrête. Passer en paysage refait l'écran et oublie le minuteur.
   - Le menu a deux ou trois boutons par ligne (texte 15 sp) et défile s'il ne tient pas.
   - Pas fait : défilement continu. Les pages sont des colonnes de la largeur de l'écran ; un défilement continu demande
     une autre mise en page entière (position, signets, surlignages, barre d'état).

9. **F : fait, pas commité (5 décembre 2026), vérifié sur le téléphone avec L'Île au trésor.**
   - La fenêtre de définition a un bouton « Plus… » : « Ajouter au vocabulaire » et « Wikipédia » (`WordActions`).
   - Ajouter au vocabulaire : la carte a le mot devant et la première définition derrière, en texte simple, coupée à
     300 lettres (`NewWord`, core). On choisit le paquet d'Apprendre ; « Vocabulaire » vient en premier s'il n'existe
     pas encore. La carte est ajoutée à la fin du fichier, les autres lignes ne changent pas ; un mot déjà dans le
     paquet n'est pas ajouté deux fois. Sans définition, rien n'est ajouté.
   - `DeckFiles` (core) : le dossier `Apprendre/Cartes`, la liste des paquets et leurs noms, pour Apprendre et SumiFlow
     (avant, dans `LearnStore` seulement). Apprendre est dans le launcher : installer aussi le launcher.
   - Wikipédia : le résumé de la page française du mot (API `page/summary`), avec la source. Le réseau vient d'Onde :
     `OndeApp` (nouvelle classe `Application` du player) donne `Net` à `Online` (sumiflow) au démarrage. Sans réseau,
     ou sans page pour ce mot : « Wikipédia ne répond pas… ». Pas testé avec le réseau (le téléphone était hors ligne).
   - Traduction : le dictionnaire « French-English Wiktionary » est déjà dans `Dictionnaires` ; ses traductions sont dans
     la fenêtre de définition, sans réseau. Pas de service de traduction en ligne.

10. **Menu du haut comme celui de KOReader : fait, commité (`0135c34`), vérifié sur le téléphone avec L'Île au trésor.**
   - Core `menu` : `TouchMenu` (onglets, pages de 10 entrées au plus qui tournent en boucle, sous-menus, « haut » qui
     revient à la page de l'entrée quittée, gestes), `MenuItem` (texte relu à chaque dessin, case, rond, grisé, trait,
     appui long), `MenuZone` (zones de KOReader : huitième du haut, milieu jusqu'au cinquième, coin du signet ; onglet
     selon le tiers touché), `MenuActivation` (toucher, balayage, jamais aucun), `SvgPath` (formes des icônes).
   - SumiFlow : `BookMenu` (entrées et noms français de KOReader, dans son ordre), `TopMenu` (dessin), `KoIcons`
     (icônes mdlight de KOReader dessinées depuis leurs SVG). L'onglet utilisé est gardé par livre (`menutab:`).
   - Android 4.4 n'affiche ni « ▸ » ni « ⌁ » : la flèche est dessinée, l'heure s'écrit « 22:15 · 100% ».
   - Pas possible : carte du livre, réglages fins de style, plugins, historique, aide ; le signe exact de la batterie
     (police spéciale). La rotation refait l'écran : le menu se ferme et Retourner / Avancer s'oublient.

11. **Menu du bas de KOReader, recherche, nuit automatique : faits, commités (`ab8d12f`), fusionnés dans `main`
    (PR #1), vérifiés sur le téléphone avec L'Île au trésor.**
   - Core `menu/ConfigMenu` : onglets d'options, chaque option une rangée de boutons (« toggle ») ou une barre de pas
     avec « − » et « + » (« buttonprogress ») ; un appui long dit la valeur actuelle et celle par défaut.
     `MenuZone` : zone CONFIG (huitième du bas, milieu jusqu'au cinquième du bas) et balayage vers le haut depuis
     le bas (`ofSwipe`).
   - SumiFlow : `BottomMenu` (dessin), `MenuLayer` (les deux menus ensemble, comme KOReader : un toucher dans le
     haut ou le bas les ouvre tous les deux ; un toucher ailleurs les ferme), `TabBar` (trait épais ouvert sur
     l'onglet). Onglets : Pivoter, Marges G/D et Haut/Bas, Interligne, Taille et Épaisseur de la police. L'onglet est
     gardé par livre (`configtab:`).
   - Bibliothèque : champ « Chercher un titre ou un auteur » (`Shelving.search` : sans casse, sans accents, les deux
     apostrophes égales).
   - Nuit automatique : `Comfort.autoNight` (premier nombre gardé : 1 nuit, 2 auto), `Comfort.at(heure)` = nuit de
     21 h à 7 h. Case « Mode nuit automatique (21 h à 7 h) » dans l'onglet Réglages ; le bouton Nuit du menu SumiFlow
     passe non → oui → auto. La couleur est revue à chaque page et au retour dans l'app.
   - Pas possible dans le menu du bas : deux colonnes, défilement continu, mode de rendu, DPI, gamma, hinting et
     crénage, onglet Réglages du document. (Espacement des mots, contraste et marges haut et bas séparées : faits
     à l'étape 14.)

12. **Rappel de la série et export des statistiques : faits, pas commités (6 décembre 2026), vérifiés sur le téléphone.**
   - Rappel : `core/learn/StreakReminder` (texte, ou rien quand le jour est gardé ou qu'il n'y a pas de série) et
     `Days.nextAt` (prochaine heure pile). `learn/StreakAlarm` : alarme exacte à 20 h, replanifiée à chaque rappel,
     au démarrage du téléphone et à chaque ouverture de l'accueil ; la notification « Série en danger » ouvre
     Apprendre.
   - Export : `core/learn/StatsExport` (une ligne par jour : date, cartes, minutes lues, objectif atteint, jour
     gelé ; points-virgules) et `Days.date`. Bouton « Exporter en tableau (CSV) » en bas de Statistiques ; le fichier
     est `Apprendre/statistiques.csv`.
   - Réinstaller l'accueil efface le choix de l'écran d'accueil : Android redemande, choisir « Accueil » puis
     « Toujours ».

13. **Roumain : prononciation et nouveaux exercices : faits, pas commités (6 décembre 2026), vérifiés sur le téléphone.**
   - `core/learn/Pronunciation` : le roumain écrit pour un lecteur français (« cinci » → « tchinntch' »), par des
     règles dans l'ordre ; chaque règle peut dire ce qu'un Français dirait sans elle (lectures fausses). Le guide
     (18 sons) est l'écran `learn/SoundsActivity`, carte « Prononciation » sous les cours. Les leçons du cours
     « Roumain » montrent la prononciation sous chaque phrase et après chaque réponse.
   - Nouveaux exercices dans toutes les langues (`Exercise.Kind`) : MEANING (choisir le français, à la fin de la
     leçon), SPELLING (le mot avec des signes, `core/learn/Spelling`, à la place du mot qui manque) ; SOUND
     (deux mots par leçon, seulement pour un cours qui a une prononciation).
   - Mutant gardé, équivalent : `Pronunciation.wrongReadings`, boucle depuis 1 au lieu de 0 (la première règle n'a
     pas de lecture fausse).
   - Paquets de cartes des modules 145, 300 et 241 (depuis Notion) copiés sur le téléphone dans `Apprendre/Cartes`
     (pas dans le dépôt : notes personnelles). Podcast HugoDécrypte ajouté à `Podcasts/.abonnements.txt`.

14. **Copie des réglages, nouveaux réglages du menu du bas : faits, pas commités (6 décembre 2026), branche
    `sumiflow/reglages-sur-la-carte`, vérifiés sur le téléphone avec L'Île au trésor.**
   - Cause du manga qui change de mode : les apps ont été installées pour la première fois le 4 décembre à 9 h 28,
     juste après la clé de signature de ce PC (9 h 17). Changer de PC oblige à désinstaller l'app, ce qui efface les
     préférences de SumiFlow (`sumiflow`), donc aussi le mode de chaque série (`mode:manga:<série>`).
   - Correction : `core/reader/KeptPrefs` (préférences ↔ texte : « genre, nom, valeur » séparés par des tabulations,
     triés par nom) et `sumiflow/PrefsCopy` (écrit `/sdcard/.dumbphone/sumiflow-reglages.tsv` 2 s après chaque
     changement, dans `.nouveau` puis renommé ; au démarrage, si les préférences sont vides, il les reprend de ce
     fichier). Écriture vérifiée sur le téléphone (52 lignes). Reprise pas testée sur le téléphone : `pm clear`
     effacerait aussi les préférences d'Onde (`positions`, `chapters`), que cette copie ne garde pas.
   - Menu du bas : « Marge du haut » et « Marge du bas » séparées (onglet des marges), « Espacement des mots »
     (Petit / Moyen / Grand : −0,08 / 0 / +0,15 em, onglet de la taille), « Contraste » (Faible / Moyen / Normal /
     Fort : le texte va vers la couleur de la page, ou noir pur / blanc pur à « Fort », onglet du contraste).
     `ReaderSettings.encode` commence par `v3` (11 champs) ; un `v2` garde ses valeurs (bas = haut, mots Moyen,
     contraste Normal). Les réglages de l'utilisateur sont `v3 NOTO_SERIF 6 3 4 5 0 1 5 1 2`.
   - Apprendre, vérifié : un cours fini montre « Terminé · 54 leçons » et n'ouvre rien (faux `cours-Roumain.tsv`,
     remis à « 1 » ensuite) ; la série sur plusieurs vrais jours marche (4 jours dans `progres.tsv`).
   - Qualité : 677 tests dans `core`, crapper sous 10 (Android CC ≤ 3), dryer sans doublon, mutator : tous les
     mutants de `KeptPrefs`, `ReaderSettings` et `ReaderCss` tués.
   - Nettoyage fait avec mon accord : `Manga/Exemple SumiFlow` et les deux PDF de test supprimés.

15. **Neuf améliorations : faites, pas commitées (6 décembre 2026), même branche, vérifiées sur le téléphone
    sauf mention contraire.**
   - Copie des réglages pour toutes les apps : `PrefsCopy` est dans `ui` (`PrefsCopy.attach(prefs, nom)`), fichiers
     `/sdcard/.dumbphone/{sumiflow,onde,accueil}-reglages.tsv`. Une première copie est faite au démarrage si le
     fichier manque. `KeptPrefs` garde aussi les ensembles de textes (genre `e`, apps cachées de l'accueil).
     Le cache `chapters` d'Onde n'est pas copié (il se refait).
   - Onde : vitesse gardée par livre audio, et une seule pour tous les épisodes d'une émission
     (`Audiobook.speedKey`, clé `speed:<clé>` ; sans vitesse à lui, un livre prend la dernière choisie).
   - Onde : minuteur `core/player/SleepTimer` : 15 min à 1 h, ou « Fin du chapitre » ; le son baisse sur les
     30 dernières secondes (`Engine.setVolume`). Sur le téléphone : choix et libellé vérifiés, pas l'arrêt réel
     (la lecture n'a pas été lancée).
   - Onde : la nuit (3 h, wifi) et avec « Actualiser », chaque émission télécharge au plus 2 épisodes sortis
     dans les 7 derniers jours, ni présents, ni en attente, ni écoutés (`core/podcast/AutoDownload`). Option
     « Nouveaux épisodes la nuit (wifi) : oui » (clé `autoDownload`, oui par défaut). Pas testé avec le réseau.
   - SumiFlow : « Statistiques de lecture » dans le dernier onglet du menu du haut (`core/reader/BookStats`) :
     temps, pages, jours, pourcentage et fin estimée (progrès par jour de calendrier entre la première et la
     dernière lecture). Seule la lecture dans SumiFlow compte (pas celle de KOReader).
   - Apprendre : le rappel de 20 h dit aussi les cartes à revoir de tous les paquets, Vocabulaire compris
     (`StreakReminder.note`, titre « Cartes à revoir » quand la série est déjà gardée). Pas vu sur le téléphone
     (il faut attendre 20 h).
   - Accueil : deuxième ligne sous la série : « Semaine : 4 / 5 jours · 12 cartes à revoir » (`HomeStats.more`,
     `LearnStore.due`).
   - Objectif de la semaine (`core/learn/WeekGoal`, du lundi au dimanche, 3 à 7 jours, 5 par défaut, fichier
     `Apprendre/.suivi/objectif-semaine`) : ligne dans la carte du jeu (Apprendre et Statistiques), un toucher le
     change.
   - SumiFlow : « Mode d'affichage : Page / Continu » dans l'onglet de l'interligne du menu du bas (clé `scroll`).
     En continu, le chapitre est une seule colonne ; une « page » est un écran moins 48 px, revus en haut de la
     suivante. Le doigt fait glisser le texte, un lancer le jette (`FreeScroll`) ; à l'arrêt, la page à l'écran
     devient la position (`sumiShown`). Toucher à droite ou à gauche : un écran de plus ou de moins. Un lancer
     au bout du chapitre passe au chapitre suivant ou précédent. Changer de mode garde les mêmes mots.
     Limites : le texte passe sous la barre d'état en bas ; le nombre de pages du livre reste estimé avec les
     pages du mode Page.
   - Qualité : 702 tests dans `core`, crapper sous 10 (Android CC ≤ 3), dryer sans doublon, mutator : tous les
     mutants de `KeptPrefs`, `BookStats`, `SleepTimer`, `Audiobook`, `AutoDownload`, `WeekGoal`, `StreakReminder`
     et `HomeStats` tués.
16. **Mode continu fini, épisodes effacés au choix, sauvegarde complète : faits, pas commités (6 décembre 2026),
    même branche, vérifiés sur le téléphone.**
   - SumiFlow, mode Continu : deux bandes de la couleur du fond, fixées à l'écran, gardent les marges du haut et du
     bas (`pager.js`, `strip`) ; le texte n'arrive plus contre la barre du bas. Une « page » est l'écran entre les
     bandes, moins 48 px revus. Le total du livre suit le mode (essai : 611 pages en Page, 678 en Continu).
   - Onde : « Écoutés effacés : jamais / après 1, 3, 7, 14 ou 30 jours » (`Listened.KEEP_DAYS`, clé `keepDays`) à
     la place de oui / non ; l'ancien « oui » devient 7 jours, « non » devient jamais.
   - Accueil → Réglages → Sauvegarde : « Sauvegarder maintenant » et « Restaurer une sauvegarde »
     (`core/backup/Backup`, `launcher/Backups`). Archive zip dans `Sauvegardes/dumbphone-AAAA-MM-JJ-hhmmss.zip` :
     `.dumbphone/`, `Apprendre/` et `Podcasts/.abonnements.txt` (pas les livres, la musique ni les épisodes). Les 5
     dernières restent. Une restauration sauvegarde d'abord les données actuelles ; elle ne remplace que les fichiers
     de l'archive (un fichier créé depuis reste). Les chemins hors de ces dossiers sont refusés.
   - Les réglages reviennent aussi dans une application ouverte : la restauration pose `{nom}-reglages.tsv.reprendre`,
     et `PrefsCopy.attach` remplace alors les réglages par la copie (une seule fois).
   - Déjà là avant, rien à faire : mot du dictionnaire → carte d'Apprendre (« Ajouter au vocabulaire »), temps du
     chapitre (toucher la barre du bas : mode « Page du livre, temps du chapitre »), objectif de lecture par jour
     (Statistiques et accueil).
   - Qualité : 718 tests dans `core`, crapper sous 10 (Android CC ≤ 3), dryer sans doublon, mutator : tous les
     mutants de `Backup` et `Listened` tués.
17. **Sauvegarde : une par jour, noms distincts, 5 archives au plus : faits, pas commités (6 décembre 2026), même
    branche, vérifiés sur le téléphone.**
   - Sauvegarde automatique : `HomeActivity.onResume` lance `Backups.saveIfDue` hors du fil principal. Elle ne fait
     une archive que si aucune n'a la date du jour (`Backup.isDue`) ; elle se tait, sauf en cas d'échec (toast).
     Les travaux de `Backups` sont `synchronized` : la sauvegarde du jour et un appui ne s'écrivent pas en même temps.
   - Une restauration efface aussi les archives en trop (avant, seul « Sauvegarder maintenant » le faisait). Elle le
     fait après avoir remis les fichiers, car l'archive remise peut être la plus ancienne.
   - Liste de restauration : `Backup.labels` montre les secondes (« à 19:59:58 ») seulement quand deux archives ont
     la même minute.
   - Qualité : 724 tests dans `core`, crapper sous 10 (Android CC ≤ 3), dryer sans doublon, mutator : 100 % sur
     `Backup`.

Idée encore ouverte : lecture à voix haute des phrases des leçons (pas de voix roumaine sur Android 4.4).
