# TP4 — HAI704I : Hôtels, agences et comparateur en gRPC

Université de Montpellier — Master 1 Informatique (ICO) — HAI704I, Architectures logicielles distribuées. Réalisé seul. Environnement : macOS, VS Code, terminal.

Ce document explique comment construire et lancer le projet, et où se trouve chaque élément de configuration. L'analyse, les choix de conception et les relevés commentés sont dans `Compte-Rendu.pdf`.

---

## 1. Le projet

### 1.1 Rôle de chaque module

Projet Maven parent `tp4-grpc`, cinq modules. Le contrat est partagé sans partager de code serveur : seuls les modules `contrat-*` sont des dépendances des autres.

| Dossier | Rôle | Port(s) | Appelle |
|---|---|---|---|
| `source/contrat-hotel` | `hotel.proto` : contrat de l'hôtel ; engendre les classes Java | — | — |
| `source/contrat-agence` | `agence.proto` : contrat de l'agence ; idem | — | — |
| `source/hotel` | serveur gRPC d'un hôtel : offres, photo, réservation, authentification des agences, persistance H2 | 9101, 9102, 9103 (trois instances ; un 4e hôtel, 9104, n'est jamais lancé) | — |
| `source/agence` | serveur gRPC pour le comparateur **et** client gRPC des hôtels ; applique la recherche en parallèle | 9201, 9202 (agence-a, agence-b) | les hôtels |
| `source/comparateur` | client en ligne de commande ; interroge les agences | — | les agences |

Chaîne d'appels : comparateur → agences → hôtels.

### 1.2 Structure des sources

```
source/
├── pom.xml                  projet parent
├── contrat-hotel/src/main/proto/hai704i/hotel/v1/hotel.proto
├── contrat-agence/src/main/proto/hai704i/agence/v1/agence.proto
├── config/                  fichiers de configuration des instances (hôtel 2, hôtel 3 lent, agence-b)
├── hotel/                   grpc/ (ServiceHotel, intercepteur, conversions)
│                            service/ (ServiceOffre, ServiceReservation, refus métier)
│                            domaine/ + depot/ (interfaces) + depot/jpa/ + configuration/
├── agence/                  domaine/ (PortHotel, offres, causes), client/ClientHotel,
│                            service/ (AgenceMetier, RechercheAgence), serveur/ServiceAgence,
│                            Configuration, Application
└── comparateur/             domaine/ (PortAgence, offres, causes), client/ClientAgence,
                             service/ (Comparateur, Recherche), Cli, Configuration, Application
```

Les classes Java des contrats sont **engendrées** par Maven dans `contrat-*/target/generated-sources/` ; elles ne sont pas dans le dépôt.

Les tests : `agence/src/test` (`AgenceMetierTest` 4 tests, `ServiceAgenceTest` 3 tests, `HotelBidon` faux hôtel) et `comparateur/src/test` (`ComparateurTest` 3 tests), soit 10 tests.

### 1.3 Dépendances et versions

| Élément | Version |
|---|---|
| JDK | 21.0.12 (compilation au niveau 17) |
| Niveau de compilation | 17 |
| Maven | 3.10.0 |
| Spring Boot (parent, hôtel) | 4.1.3 |
| grpc-java | 1.84.1 |
| protobuf | 4.36.2 |
| Plugin protobuf Maven | `io.github.ascopes:protobuf-maven-plugin` 5.1.12 |
| Base de données (hôtel) | H2 (fichier), Spring Data JPA |
| Tests | JUnit 5, `grpc-inprocess` (canal en mémoire) |

L'hôtel utilise le démarreur Spring gRPC (`spring-boot-starter-grpc-server`) et Spring Data JPA. L'agence et le comparateur utilisent gRPC Java sans Spring ; le plugin Spring Boot ne sert qu'à fabriquer un JAR exécutable.

### 1.4 Où sont configurées les adresses

Aucune adresse n'est écrite dans le code Java.

- **Hôtels interrogés par une agence** : propriété `agence.hotels` de `agence/src/main/resources/agence.properties` (agence-a) et de `config/agence-b.properties` (agence-b), sous la forme `hotel1=localhost:9101,hotel2=localhost:9102,hotel3=localhost:9103,hotel4=localhost:9104`. `hotel4` n'est jamais démarré : il représente un hôtel arrêté.
- **Agences interrogées par le comparateur** : propriété `comparateur.agences` de `comparateur/src/main/resources/comparateur.properties` : `agence-a=localhost:9201,agence-b=localhost:9202`.
- **Délais d'attente (deadlines)** : `agence.deadline-ms=2000` (agence → hôtel), `comparateur.deadline-recherche-ms=6000` (flux complet de recherche), `comparateur.deadline-appel-ms=3000` (consulter, photo, réserver).

### 1.5 Où sont configurés les agences, leurs secrets et leurs tarifs

Dans le fichier de chaque **hôtel**, propriété `hotel.agences`, au format `identité:secret:pourcentage:droits` (droits : `R` lire, `W` réserver). Par exemple, pour l'hôtel 1 (`application.properties`) : `agence-a:secret-a:90:RW,agence-b:secret-b:105:R` ; pour l'hôtel 2 (`config/hotel-2.properties`) : `agence-a:secret-a:95:RW,agence-b:secret-b:100:RW`. Le prix d'un séjour est `prix de base × nuits × pourcentage / 100`. Côté **agence**, l'identité et le secret envoyés sont `agence.id` et `agence.secret` (fichiers `agence.properties` et `config/agence-b.properties`). Les secrets sont des valeurs fictives d'essai ; ils ne sont jamais écrits dans le journal.

### 1.6 Autres propriétés utiles (hôtel)

| Propriété | Effet |
|---|---|
| `spring.grpc.server.port` | port gRPC de l'hôtel |
| `hotel.nom` | nom de l'hôtel |
| `hotel.chambres` | chambres : `id:type:lits:prixDeBaseEnCentimes`, séparées par des virgules |
| `hotel.latence-ms` | latence simulée (5000 ms pour l'hôtel lent) |
| `hotel.panne` | `true` rend l'hôtel indisponible (statut `UNAVAILABLE`) |
| `spring.datasource.url` | fichier H2 de l'hôtel (`./donnees/hotel`, `hotel2`, `hotel3`) |

Les photos des chambres sont dans `hotel/src/main/resources/photos/`.

### 1.7 Parties bonus

Aucune partie bonus (B à E) n'est traitée.

---

## 2. Construire et lancer

Toutes les commandes se lancent depuis le dossier `source/` (la base H2 y est créée dans `./donnees/`). Prérequis : JDK 17 ou plus, Maven 3.9 ou plus.

### 2.1 Démarrage rapide

```bash
cd source
mvn clean package -DskipTests     # construit les cinq modules et les JAR exécutables
```

Puis ouvrir **six terminaux**, chacun dans `source/`, et lancer dans cet ordre : hôtels, agences, comparateur. Chaque commande est détaillée en 2.2.

Si la construction échoue avec des classes « en double » (fichiers `X 2.java`), c'est une copie parasite dans `target/` : `mvn clean` règle le problème.

### 2.2 Lancer les processus et vérifier qu'ils sont prêts

| Terminal | Commande (depuis `source/`) | Ligne attendue dans la console |
|---|---|---|
| 1 — hôtel 1 (9101) | `java -jar hotel/target/hotel-1.0.0.jar` | `gRPC Server started, listening on address: ... port: 9101`, puis `Base initialisée : 3 chambre(s).` (au premier démarrage ; ensuite `Base déjà peuplée : 3 chambre(s).`) |
| 2 — hôtel 2 (9102) | `java -jar hotel/target/hotel-1.0.0.jar --spring.config.additional-location=config/hotel-2.properties` | idem, port 9102 |
| 3 — hôtel 3, **lent** (9103, 5000 ms) | `java -jar hotel/target/hotel-1.0.0.jar --spring.config.additional-location=config/hotel-3-lent.properties` | idem, port 9103, 2 chambres |
| — hôtel 4 (9104) | **ne pas le lancer** : c'est l'hôtel arrêté | — |
| 4 — agence-a (9201) | `java -jar agence/target/agence-1.0.0.jar` | `Agence agence-a : gRPC à l'écoute sur le port 9201, 4 hôtel(s) configuré(s), deadline 2000 ms` |
| 5 — agence-b (9202) | `java -jar agence/target/agence-1.0.0.jar config/agence-b.properties` | idem, `agence-b`, port 9202 |
| 6 — comparateur | `java -jar comparateur/target/comparateur-1.0.0.jar` | `Comparateur d'hôtels. Tapez « aide » pour la liste des commandes.` puis l'invite `>` |

L'ordre hôtels, agences, comparateur n'est pas imposé par le code (un hôtel ou une agence absents sont traités comme une panne partielle) mais évite des erreurs au démarrage.

**Jeu de données fictif.** Au premier démarrage, chaque hôtel crée ses chambres si sa base est vide : hôtel 1 (Hotel Antigone) C-1 Simple 65 €, C-2 Double 90 €, C-3 Familiale 130 € ; hôtel 2 (Hotel du Port) P-1 Simple 55 €, P-2 Double 78 €, P-3 Triple 98 €, P-4 Suite 150 € ; hôtel 3 (Hotel Lenteur) L-1 Simple 45 €, L-2 Double 65 € (prix de base par nuit ; les agences appliquent leur pourcentage, voir 1.5).

### 2.3 Utiliser le comparateur

Dans le terminal 6, taper `aide` pour afficher la liste des commandes.

| Commande | Effet |
|---|---|
| `chercher <arrivee> <depart> <personnes> [prixMaxEuros]` | recherche ; les résultats s'affichent dès qu'ils arrivent, puis un classement par prix ; les hôtels ou agences qui n'ont pas répondu sont nommés avec leur cause |
| `consulter <n>` | détail de l'offre n° n du dernier classement |
| `photo <n>` | enregistre la photo dans un fichier `photo-<offre>.jpg` du dossier courant et l'ouvre sur macOS |
| `reserver <n> <nom> <prenom>` | réserve l'offre n |
| `rejouer` | renvoie la dernière réservation avec le **même** `id_demande` : même référence, pas de double réservation |
| `aide` | affiche cette liste |
| `quitter` | quitte la CLI |

Conventions de saisie : les dates s'écrivent `aaaa-mm-jj` ; `n` est le numéro de l'offre dans le **dernier** classement affiché (il faut d'abord faire un `chercher`) ; un nombre invalide ou un numéro inconnu est signalé sans interrompre le programme ; les refus s'affichent sous forme de causes (`LENT`, `INDISPONIBLE`, `REFUSE`…).

Exemple de session (extrait raccourci, relevé complet dans `releves/A6/01-cli-parcours-complet.txt`) :

```
> chercher 2027-04-10 2027-04-13 2
Recherche 2027-04-10 -> 2027-04-13, 2 personne(s)...
  [  362 ms] hôtel hotel4 via agence-a : ECHEC INDISPONIBLE
  [  677 ms] agence-a / hotel1 : 2 offre(s)
             243,00 EUR  hotel1/C-2  Double
  ...
  [ 2424 ms] hôtel hotel3 via agence-a : ECHEC LENT
Classement final par prix :
   1. 222,30 EUR  agence-a hotel2/P-2 Double    2 lit(s)  (Hotel du Port)
   2. 234,00 EUR  agence-b hotel2/P-2 Double    2 lit(s)  (Hotel du Port)
   ...
> reserver 1 Dupont Marie
  Réservation confirmée. Référence : R-1BF13E68, 222,30 EUR (id_demande cmp-c7c4...)
> rejouer
  Rejeu avec le même id_demande : cmp-c7c4...
  Réservation confirmée. Référence : R-1BF13E68, 222,30 EUR (id_demande cmp-c7c4...)
```

Démonstration de l'agence seule, sans comparateur : `java -jar agence/target/agence-1.0.0.jar --demo`.

### 2.4 Arrêter et repartir de zéro

- **Arrêt propre** : `quitter` dans le comparateur, puis `Ctrl+C` dans chaque terminal d'agence et d'hôtel (l'agence ferme ses canaux).
- **Persistance** : chaque hôtel garde ses chambres, ses réservations et ses clés de rejeu dans un fichier H2 : après un arrêt et un redémarrage, `rejouer` rend la même référence.
- **Bases H2** (mode fichier, une par hôtel) : `jdbc:h2:file:./donnees/hotel` (hôtel 1), `./donnees/hotel2`, `./donnees/hotel3`.
- **Repartir d'une base vide** : arrêter les hôtels, supprimer le dossier `donnees/`, relancer. Chaque hôtel recrée ses chambres.

### 2.5 Tests automatisés

```bash
cd source
mvn test -pl agence,comparateur -am
```

Dix tests : le métier de l'agence sans réseau avec de faux hôtels (4), le service gRPC de l'agence appelé par un vrai stub sur un canal en mémoire (3), le comparateur avec de fausses agences (3). Attendu : `Tests run: 10, Failures: 0`, `BUILD SUCCESS`. Aucun processus ni port n'est nécessaire. `mvn clean` supprime aussi les JAR : refaire `mvn clean package -DskipTests` avant de relancer les processus.

### 2.6 Explorer avec Postman

Les serveurs exposent la **réflexion** (aucun fichier `.proto` à importer) :

1. Postman, nouvelle requête gRPC, adresse `localhost:9101` (hôtel) ou `localhost:9201` (agence).
2. Onglet *Service definition* : *Using server reflection*.
3. Pour l'hôtel, onglet *Metadata* : `agence-id` = `agence-a` et `agence-secret` = `secret-a` (ou `agence-b` / `secret-b`). Sans ces métadonnées, l'appel est refusé en `UNAUTHENTICATED`.
4. Choisir la méthode (`RechercherOffres`, `ConsulterOffre`, `ObtenirPhoto`, `Reserver` pour l'hôtel) et envoyer le message.

---

## 3. Autres éléments rendus

| Élément | Emplacement |
|---|---|
| Compte-rendu | `Compte-Rendu.pdf` |
| Relevés Postman et sorties de terminal | `releves/A0/` (service public), `releves/A3/` (hôtel : recherche, statuts, rejeu), `releves/A4/` (défaillance partielle), `releves/A5/` (flux, annulation, réservation via l'agence), `releves/A6/` (CLI et tests), `releves/A7/` (évolution du contrat) |
| Vidéo de démonstration | `video/demonstration.mp4` ou lien dans `liens.txt` |
| Dépôt Git | [URL À INSÉRER] (aussi dans `liens.txt`) |
