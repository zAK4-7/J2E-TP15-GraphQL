package com.example.banque;

import com.example.banque.entities.Compte;
import com.example.banque.entities.TypeCompte;
import com.example.banque.entities.TypeTransaction;
import com.example.banque.repositories.CompteRepository;
import com.example.banque.repositories.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * End-to-end GraphQL tests executed over HTTP against the real schema.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
@ActiveProfiles("test")
class CompteGraphQLTest {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @Autowired
    private CompteRepository compteRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @BeforeEach
    void clean() {
        transactionRepository.deleteAll();
        compteRepository.deleteAll();
    }

    private Long createCompte(double solde, TypeCompte type, String date) {
        String query = """
                mutation($c: CompteRequest) {
                  saveCompte(compte: $c) { id solde type dateCreation }
                }
                """;

        Integer id = graphQlTester.document(query)
                .variable("c", java.util.Map.of("solde", solde, "dateCreation", date, "type", type.name()))
                .execute()
                .path("saveCompte.id")
                .entity(Integer.class)
                .get();

        return id.longValue();
    }

    @Test
    void saveCompteShouldPersistAndReturnTheAccount() {
        String query = """
                mutation {
                  saveCompte(compte: {solde: 2000.0, dateCreation: "2024-11-18", type: EPARGNE}) {
                    id solde type dateCreation
                  }
                }
                """;

        graphQlTester.document(query)
                .execute()
                .path("saveCompte.solde").entity(Double.class).isEqualTo(2000.0)
                .path("saveCompte.type").entity(String.class).isEqualTo("EPARGNE")
                .path("saveCompte.dateCreation").entity(String.class).isEqualTo("2024-11-18");

        assertEquals(1, compteRepository.count());
    }

    @Test
    void allComptesShouldReturnEveryAccount() {
        createCompte(1500.0, TypeCompte.COURANT, "2024-11-18");
        createCompte(3000.0, TypeCompte.EPARGNE, "2024-11-17");

        graphQlTester.document("{ allComptes { id solde type } }")
                .execute()
                .path("allComptes").entityList(Object.class).hasSize(2);
    }

    @Test
    void compteByIdShouldReturnTheAccount() {
        Long id = createCompte(1500.0, TypeCompte.COURANT, "2024-11-18");

        graphQlTester.document("query($id: ID) { compteById(id: $id) { id solde type } }")
                .variable("id", id)
                .execute()
                .path("compteById.solde").entity(Double.class).isEqualTo(1500.0);
    }

    @Test
    void compteByIdShouldReturnAnErrorWhenUnknown() {
        graphQlTester.document("{ compteById(id: 4242) { id } }")
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("Compte 4242 not found"));
    }

    @Test
    void totalSoldeShouldAggregateTheBalances() {
        createCompte(1000.0, TypeCompte.COURANT, "2024-11-18");
        createCompte(3000.0, TypeCompte.EPARGNE, "2024-11-17");

        graphQlTester.document("{ totalSolde { count sum average } }")
                .execute()
                .path("totalSolde.count").entity(Integer.class).isEqualTo(2)
                .path("totalSolde.sum").entity(Double.class).isEqualTo(4000.0)
                .path("totalSolde.average").entity(Double.class).isEqualTo(2000.0);
    }

    @Test
    void addTransactionShouldAttachItToTheAccount() {
        Long id = createCompte(1500.0, TypeCompte.COURANT, "2024-11-18");

        String query = """
                mutation($t: TransactionRequest) {
                  addTransaction(transaction: $t) { id montant type compteId }
                }
                """;

        graphQlTester.document(query)
                .variable("t", java.util.Map.of(
                        "compteId", id, "montant", 500.0,
                        "date", "2024/11/18", "type", TypeTransaction.DEPOT.name()))
                .execute()
                .path("addTransaction.montant").entity(Double.class).isEqualTo(500.0)
                .path("addTransaction.type").entity(String.class).isEqualTo("DEPOT");

        assertEquals(1, transactionRepository.count());
    }

    @Test
    void addTransactionShouldFailWhenTheAccountDoesNotExist() {
        String query = """
                mutation {
                  addTransaction(transaction: {compteId: 999, montant: 100.0, date: "2024-11-18", type: DEPOT}) {
                    id
                  }
                }
                """;

        graphQlTester.document(query)
                .execute()
                .errors()
                .expect(error -> error.getMessage().contains("Compte 999 not found"));
    }

    @Test
    void compteTransactionsShouldReturnTheAccountOperations() {
        Long id = createCompte(1500.0, TypeCompte.COURANT, "2024-11-18");
        Compte compte = compteRepository.findById(id).orElseThrow();
        transactionRepository.save(new com.example.banque.entities.Transaction(
                null, 500.0, new java.util.Date(), TypeTransaction.DEPOT, compte));
        transactionRepository.save(new com.example.banque.entities.Transaction(
                null, 200.0, new java.util.Date(), TypeTransaction.RETRAIT, compte));

        graphQlTester.document("query($id: ID) { compteTransactions(id: $id) { id montant type } }")
                .variable("id", id)
                .execute()
                .path("compteTransactions").entityList(Object.class).hasSize(2);
    }

    @Test
    void transactionStatsShouldSplitDepositsAndWithdrawals() {
        Long id = createCompte(1000.0, TypeCompte.COURANT, "2024-11-18");
        Compte compte = compteRepository.findById(id).orElseThrow();
        transactionRepository.save(new com.example.banque.entities.Transaction(
                null, 500.0, new java.util.Date(), TypeTransaction.DEPOT, compte));
        transactionRepository.save(new com.example.banque.entities.Transaction(
                null, 1200.0, new java.util.Date(), TypeTransaction.DEPOT, compte));
        transactionRepository.save(new com.example.banque.entities.Transaction(
                null, 200.0, new java.util.Date(), TypeTransaction.RETRAIT, compte));

        graphQlTester.document("{ transactionStats { count sumDepots sumRetraits } }")
                .execute()
                .path("transactionStats.count").entity(Integer.class).isEqualTo(3)
                .path("transactionStats.sumDepots").entity(Double.class).isEqualTo(1700.0)
                .path("transactionStats.sumRetraits").entity(Double.class).isEqualTo(200.0);
    }

    @Test
    void invalidDateShouldProduceAReadableError() {
        String query = """
                mutation {
                  saveCompte(compte: {solde: 10.0, dateCreation: "18-11-2024", type: COURANT}) { id }
                }
                """;

        graphQlTester.document(query)
                .execute()
                .errors()
                .satisfy(errors -> assertEquals(1, errors.size()));
    }
}