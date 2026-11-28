package com.example.banque.config;

import com.example.banque.entities.Compte;
import com.example.banque.entities.Transaction;
import com.example.banque.entities.TypeCompte;
import com.example.banque.entities.TypeTransaction;
import com.example.banque.repositories.CompteRepository;
import com.example.banque.repositories.TransactionRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Seeds a few accounts and transactions so GraphiQL has data to query.
 */
@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seed(CompteRepository compteRepository, TransactionRepository transactionRepository) {
        return args -> {
            if (compteRepository.count() > 0) {
                return;
            }

            Compte courant = compteRepository.save(
                    new Compte(null, 1500.0, date(2024, 11, 18), TypeCompte.COURANT));
            Compte epargne = compteRepository.save(
                    new Compte(null, 3000.0, date(2024, 11, 17), TypeCompte.EPARGNE));
            compteRepository.save(new Compte(null, 2500.0, date(2024, 11, 16), TypeCompte.EPARGNE));

            transactionRepository.save(new Transaction(null, 500.0, date(2024, 11, 18), TypeTransaction.DEPOT, courant));
            transactionRepository.save(new Transaction(null, 200.0, date(2024, 11, 19), TypeTransaction.RETRAIT, courant));
            transactionRepository.save(new Transaction(null, 1000.0, date(2024, 11, 17), TypeTransaction.DEPOT, epargne));

            System.out.println("Seeded " + compteRepository.count() + " accounts and "
                    + transactionRepository.count() + " transactions.");
        };
    }

    private static Date date(int year, int month, int day) {
        return Date.from(LocalDate.of(year, month, day).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}