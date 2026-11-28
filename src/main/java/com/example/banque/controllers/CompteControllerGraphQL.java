package com.example.banque.controllers;

import com.example.banque.entities.Compte;
import com.example.banque.entities.Transaction;
import com.example.banque.entities.TypeTransaction;
import com.example.banque.repositories.CompteRepository;
import com.example.banque.exceptions.BusinessException;
import com.example.banque.repositories.TransactionRepository;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

/**
 * GraphQL controller: every method is bound to a field of schema.graphqls.
 *
 * <p>@QueryMapping -> Query fields, @MutationMapping -> Mutation fields,
 * @Argument -> GraphQL arguments. Write operations are transactional so a
 * failure cannot leave a half applied change.</p>
 */
@Controller
@AllArgsConstructor
public class CompteControllerGraphQL {

    private final CompteRepository compteRepository;
    private final TransactionRepository transactionRepository;

    // ------------------------------------------------------------------
    // Queries on accounts
    // ------------------------------------------------------------------

    @QueryMapping
    public List<Compte> allComptes() {
        return compteRepository.findAll();
    }

    @QueryMapping
    public Compte compteById(@Argument Long id) {
        return compteRepository.findById(id)
                .orElseThrow(() -> new BusinessException(String.format("Compte %s not found", id)));
    }

    @QueryMapping
    public Map<String, Object> totalSolde() {
        long count = compteRepository.count();
        double sum = compteRepository.sumSoldes();
        double average = count > 0 ? sum / count : 0;

        return Map.of(
                "count", count,
                "sum", sum,
                "average", average);
    }

    // ------------------------------------------------------------------
    // Mutations on accounts
    // ------------------------------------------------------------------

    @MutationMapping
    @Transactional
    public Compte saveCompte(@Argument("compte") CompteRequest compte) {
        Compte entity = new Compte();
        entity.setSolde(compte.getSolde() == null ? 0d : compte.getSolde());
        entity.setDateCreation(DateParser.parseOrToday(compte.getDateCreation()));
        entity.setType(compte.getType());
        return compteRepository.save(entity);
    }

    // ------------------------------------------------------------------
    // Queries on transactions
    // ------------------------------------------------------------------

    @QueryMapping
    public List<Transaction> allTransactions() {
        return transactionRepository.findAll();
    }

    @QueryMapping
    public List<Transaction> compteTransactions(@Argument Long id) {
        Compte compte = compteRepository.findById(id)
                .orElseThrow(() -> new BusinessException(String.format("Compte %s not found", id)));
        return transactionRepository.findByCompte(compte);
    }

    @QueryMapping
    public Map<String, Object> transactionStats() {
        long count = transactionRepository.count();
        double sumDepots = transactionRepository.sumByType(TypeTransaction.DEPOT);
        double sumRetraits = transactionRepository.sumByType(TypeTransaction.RETRAIT);

        return Map.of(
                "count", count,
                "sumDepots", sumDepots,
                "sumRetraits", sumRetraits);
    }

    // ------------------------------------------------------------------
    // Mutations on transactions
    // ------------------------------------------------------------------

    /**
     * Adds a transaction to an existing account. The account must exist,
     * otherwise a GraphQL error "Compte X not found" is returned.
     */
    @MutationMapping
    @Transactional
    public Transaction addTransaction(@Argument("transaction") TransactionRequest transactionRequest) {
        if (transactionRequest == null || transactionRequest.getCompteId() == null) {
            throw new BusinessException("Transaction must reference a compteId");
        }

        Compte compte = compteRepository.findById(transactionRequest.getCompteId())
                .orElseThrow(() -> new BusinessException(
                        String.format("Compte %s not found", transactionRequest.getCompteId())));

        Transaction transaction = new Transaction();
        transaction.setMontant(transactionRequest.getMontant() == null ? 0d : transactionRequest.getMontant());
        transaction.setDate(DateParser.parseOrToday(transactionRequest.getDate()));
        transaction.setType(transactionRequest.getType());
        transaction.setCompte(compte);

        return transactionRepository.save(transaction);
    }
}

