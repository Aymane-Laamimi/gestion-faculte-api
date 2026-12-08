# Gestion de faculté

Mini-projet individuel du module **Architecture orientée services et APIs**. Le projet gère les filières et les étudiants avec trois services Spring Boot, deux bases MySQL, des API protégées par des JWT et une projection de filières alimentée par Kafka.

## 1. Préparer le poste

Installer Java 21, Maven 3.9+, MySQL 8 et Kafka 3.9.1. Les commandes ci-dessous s’exécutent dans PowerShell sur Windows. Vérifier `java -version` et `mvn -version` avant de compiler. IntelliJ IDEA peut également lancer les trois applications avec le JDK et Maven configurés dans l’IDE.

Dans MySQL, ouvrir une session administrateur puis créer les bases et les deux comptes de démonstration. Les mots de passe des comptes MySQL peuvent être personnalisés. Utiliser ensuite les mêmes valeurs dans les variables de chaque service.

```sql
CREATE DATABASE IF NOT EXISTS filiere_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS etudiant_db CHARACTER SET utf8mb4;

CREATE USER IF NOT EXISTS 'faculte_api'@'localhost' IDENTIFIED BY 'faculte123';
CREATE USER IF NOT EXISTS 'etudiant_api'@'localhost' IDENTIFIED BY 'etudiant123';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX ON filiere_db.* TO 'faculte_api'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX ON etudiant_db.* TO 'etudiant_api'@'localhost';
```

Les services créent leurs tables au démarrage. `filiere_db.filieres` appartient au service Filière. `etudiant_db.etudiants` et `etudiant_db.filieres_snapshot` appartiennent au service Étudiant.

## 2. Démarrer Kafka

Extraire la [distribution Apache Kafka 3.9.1](https://archive.apache.org/dist/kafka/3.9.1/) dans un dossier court, par exemple `C:\kafka`. Dans `config/kraft/server.properties`, utiliser les paramètres locaux ci-dessous et conserver les autres paramètres du fichier distribué.

```properties
process.roles=broker,controller
node.id=1
controller.quorum.voters=1@localhost:9093
listeners=PLAINTEXT://localhost:9092,CONTROLLER://localhost:9093
advertised.listeners=PLAINTEXT://localhost:9092
inter.broker.listener.name=PLAINTEXT
controller.listener.names=CONTROLLER
listener.security.protocol.map=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
log.dirs=C:/kafka/data-kraft
```

Premier démarrage uniquement, sur un dossier de données vierge :

```powershell
Set-Location 'C:\kafka'
$clusterId = java -cp 'libs/*' kafka.tools.StorageTool random-uuid
java -cp 'libs/*' kafka.tools.StorageTool format -t $clusterId -c 'config/kraft/server.properties'
```

Dans un terminal dédié, démarrer le broker au premier plan :

```powershell
Set-Location 'C:\kafka'
java '-Dlog4j.configuration=file:config/log4j.properties' '-Dkafka.logs.dir=logs' `
  -cp 'libs/*' kafka.Kafka 'config/kraft/server.properties'
```

Dans un autre terminal, créer le topic de l’atelier :

```powershell
Set-Location 'C:\kafka'
java -cp 'libs/*' org.apache.kafka.tools.TopicCommand --bootstrap-server localhost:9092 `
  --create --if-not-exists --topic faculte.filieres.v1 --partitions 1 --replication-factor 1
```

## 3. Démarrer les trois services

Ouvrir un terminal par service. Exécuter les commandes depuis la racine du projet dans chacun. Garder les terminaux ouverts et utiliser `Ctrl+C` pour arrêter le service correspondant.

**Authentification — port 9000**

```powershell
Set-Location auth-service
if (-not (Test-Path 'keys/private.pem')) { java GenerateKeys.java }
mvn package
java -jar 'target/auth-service-1.0.0-SNAPSHOT.jar'
```

La paire RSA reste dans `auth-service/keys/`. Le point d’accès `/.well-known/jwks.json` publie la partie publique. Les comptes locaux de démonstration sont `admin` / `admin123` et `user` / `user123`.

**Filière — port 8081**

```powershell
Set-Location filiere-service
$env:FACULTE_DB_PASSWORD = 'faculte123'
mvn package
java -jar 'target/filiere-service-1.0.0-SNAPSHOT.jar'
```

**Étudiant — port 8082**

```powershell
Set-Location etudiant-service
$env:ETUDIANT_DB_PASSWORD = 'etudiant123'
mvn package
java -jar 'target/etudiant-service-1.0.0-SNAPSHOT.jar'
```

Swagger UI est disponible pour les [filières](http://127.0.0.1:8081/swagger-ui/index.html) et les [étudiants](http://127.0.0.1:8082/swagger-ui/index.html). Pour appeler une API métier, utiliser le jeton d’accès dans le champ **Bearer Token**.

## 4. Vérifier le fonctionnement dans Postman

1. Envoyer un `POST` à `http://127.0.0.1:9000/api/auth/login` avec le corps JSON `{"username":"admin","password":"admin123"}`. La réponse `200` contient `accessToken` et `refreshToken`.
2. Avec l’`accessToken` administrateur en **Bearer Token**, envoyer un `POST` à `http://127.0.0.1:8081/api/filieres` avec `{"code":"DCC-DEMO","libelle":"DevOps et Cloud Computing"}`. Noter l’identifiant renvoyé dans la réponse `201`. Le service Filière publie l’événement `CREATED` dans Kafka.
3. Attendre la ligne `Projection filière CREATED` dans le terminal Étudiant. Envoyer ensuite un `POST` à `http://127.0.0.1:8082/api/etudiants` avec le même jeton et le corps `{"nom":"Alami","prenom":"Nour","cne":"D137902846","filiereId":1}`. Remplacer `1` par l’identifiant de la filière obtenu à l’étape précédente.
4. Refaire la connexion avec `user` / `user123`. Appeler `GET http://127.0.0.1:8082/api/etudiants/{id}` avec le jeton de ce compte et l’identifiant de l’étudiant. La réponse `200` inclut l’objet `filiere`. Une lecture sans jeton renvoie `401`. Une création avec le jeton `USER` renvoie `403`.

Pour renouveler les jetons, envoyer `POST /api/auth/refresh` sur le port `9000` avec le champ JSON `refreshToken`. Pour rejouer le scénario sur la même base, choisir un nouveau code de filière et un nouveau CNE de démonstration.
