# J2E-TP15 — Service GraphQL avec Spring Boot

TP 15 du cours *Architecture Microservices* — API GraphQL de gestion de comptes bancaires avec **Spring for GraphQL**, JPA et H2.

## Query 1
<img width="1852" height="912" alt="image" src="https://github.com/user-attachments/assets/5c82a854-1685-4567-bad3-6e49971f8749" />

## Query 2
<img width="1860" height="948" alt="image" src="https://github.com/user-attachments/assets/6fe0e296-d8fb-4967-9dfd-ab60a75e73c5" />

## Query 3
<img width="1858" height="947" alt="image" src="https://github.com/user-attachments/assets/aafc2f3c-6fa1-4623-8cea-df05d0ce1381" />

## Mutation 1
<img width="1862" height="947" alt="image" src="https://github.com/user-attachments/assets/c0c7d244-95c7-4959-b30e-dc7ae8aac116" />

## Query 4
<img width="1862" height="946" alt="image" src="https://github.com/user-attachments/assets/bcda5faa-a4a6-471b-a687-3e29ab7d9bb7" />


## Stack

`Java 17` · `Spring Boot 3.3` · `Spring for GraphQL` · `Spring Data JPA` · `H2` · `Lombok`

## Lancer

```bash
mvn spring-boot:run     # http://localhost:8082
mvn test
```

| URL | Rôle |
|---|---|
| `POST /graphql` | endpoint GraphQL |
| `/graphiql` | interface de test (chargée depuis unpkg.com) |
| `/h2-console` | console H2 (`jdbc:h2:mem:banque`, user `sa`) |

3 comptes et 3 transactions sont insérés au démarrage.

## Schéma (`src/main/resources/graphql/schema.graphqls`)

```graphql
enum TypeCompte { COURANT EPARGNE }
enum TypeTransaction { DEPOT RETRAIT }

type Compte { id: ID, solde: Float, dateCreation: String, type: TypeCompte, transactions: [Transaction] }
type Transaction { id: ID, montant: Float, date: String, type: TypeTransaction, compteId: ID }
type SoldeStats { count: Int, sum: Float, average: Float }
type TransactionStats { count: Int, sumDepots: Float, sumRetraits: Float }

input CompteRequest { solde: Float, dateCreation: String, type: TypeCompte }
input TransactionRequest { compteId: Int, montant: Float, date: String, type: TypeTransaction }

type Query {
    allComptes: [Compte]
    compteById(id: ID): Compte
    totalSolde: SoldeStats
    allTransactions: [Transaction]
    compteTransactions(id: ID): [Transaction]
    transactionStats: TransactionStats
}

type Mutation {
    saveCompte(compte: CompteRequest): Compte
    addTransaction(transaction: TransactionRequest): Transaction
}
```

## Architecture

```
controllers/  CompteControllerGraphQL   @QueryMapping / @MutationMapping / @Argument
              CompteFieldResolver      formatte dateCreation + résout transactions
              TransactionFieldResolver formatte date + expose compteId
              DateParser               accepte yyyy-MM-dd et yyyy/MM/dd
              CompteRequest, TransactionRequest   input types
entities/     Compte, Transaction, TypeCompte, TypeTransaction
repositories/ CompteRepository (sumSoldes), TransactionRepository (sumByType)
exceptions/   GraphQLExceptionHandler (DataFetcherExceptionResolverAdapter), BusinessException
config/       DataInitializer
```

## Exemples testés en réel

### Requête avec transactions imbriquées

```graphql
query { compteById(id: 1) { id solde type transactions { id montant type } } }
```

```json
{"data":{"compteById":{"id":"1","solde":1500.0,"type":"COURANT",
  "transactions":[{"id":"1","montant":500.0,"type":"DEPOT"},
                  {"id":"2","montant":200.0,"type":"RETRAIT"}]}}}
```

### Mutation d'ajout de transaction

```graphql
mutation { addTransaction(transaction: {compteId: 1, montant: 500.0, date: "2024/11/18", type: DEPOT}) {
  id montant type compteId } }
```

### Statistiques

```graphql
query { totalSolde { count sum average } }
# {"data":{"totalSolde":{"count":3,"sum":7000.0,"average":2333.33}}}

query { transactionStats { count sumDepots sumRetraits } }
# {"data":{"transactionStats":{"count":4,"sumDepots":2000.0,"sumRetraits":200.0}}}
```

### Gestion des erreurs

```graphql
query { compteById(id: 4242) { id } }
```

```json
{"errors":[{"message":"Compte 4242 not found","path":["compteById"],
            "extensions":{"classification":"BAD_REQUEST"}}],"data":{"compteById":null}}
```

`GraphQLExceptionHandler` étend `DataFetcherExceptionResolverAdapter` : les erreurs métier
(`BusinessException`) gardent leur message en `BAD_REQUEST`, les erreurs techniques sont
masquées en `INTERNAL_ERROR`.

## Tests

**10/10** — `CompteGraphQLTest` avec `HttpGraphQlTester` (requêtes HTTP réelles sur le schéma) :

| Test | Vérifie |
|---|---|
| `saveCompteShouldPersistAndReturnTheAccount` | mutation + persistance + date formatée |
| `allComptesShouldReturnEveryAccount` | liste |
| `compteByIdShouldReturnTheAccount` | requête avec variable `$id` |
| `compteByIdShouldReturnAnErrorWhenUnknown` | message d'erreur métier |
| `totalSoldeShouldAggregateTheBalances` | count / sum / average |
| `addTransactionShouldAttachItToTheAccount` | mutation transaction |
| `addTransactionShouldFailWhenTheAccountDoesNotExist` | erreur sur compte absent |
| `compteTransactionsShouldReturnTheAccountOperations` | transactions d'un compte |
| `transactionStatsShouldSplitDepositsAndWithdrawals` | agrégats par type |
| `invalidDateShouldProduceAReadableError` | date invalide |

## Pièges rencontrés et corrigés

1. **`HttpGraphQlTester` ne démarrait pas** — il lui faut un `WebTestClient`, donc
   `spring-boot-starter-webflux` en `test`. Ajouté au `pom.xml`.
2. **`dateCreation` renvoyait `null`** — `java.util.Date.toString()` n'est pas une date ISO.
   Résolu par un `@SchemaMapping(typeName = "Compte", field = "dateCreation")`.
3. **`UnsupportedOperationException` sur les dates** — Hibernate renvoie des `java.sql.Date`,
   dont `toInstant()` lève une exception. Remplacement par `Instant.ofEpochMilli(date.getTime())`.
4. **`addTransaction` recevait un `compteId` null** — dans un `input`, un `ID` ne se convertit
   pas en `Long` par défaut ; le schéma utilise `compteId: Int`.
5. **Arguments non liés** — `@Argument("transaction")` / `@Argument("compte")` explicites,
   sinon Spring ne relie pas l'objet d'entrée.
6. **`RuntimeException` masquait le message** — introduction de `BusinessException` pour
   distinguer erreurs métier et erreurs techniques.

Auteur : [zAK4-7](https://github.com/zAK4-7)
