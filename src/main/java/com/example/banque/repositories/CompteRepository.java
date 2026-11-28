package com.example.banque.repositories;

import com.example.banque.entities.Compte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for the bank accounts.
 */
@Repository
public interface CompteRepository extends JpaRepository<Compte, Long> {

    /**
     * Sum of every balance. COALESCE avoids a null result on an empty table.
     */
    @Query("select coalesce(sum(c.solde), 0) from Compte c")
    double sumSoldes();
}