package com.example.banque.repositories;

import com.example.banque.entities.Compte;
import com.example.banque.entities.Transaction;
import com.example.banque.entities.TypeTransaction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for the transactions.
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByCompte(Compte compte);

    List<Transaction> findByCompteId(Long compteId);

    /**
     * Sum of the amounts for one transaction type (DEPOT or RETRAIT).
     */
    @Query("select coalesce(sum(t.montant), 0) from Transaction t where t.type = :type")
    double sumByType(@Param("type") TypeTransaction type);
}