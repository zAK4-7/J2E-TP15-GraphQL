package com.example.banque.controllers;

import com.example.banque.entities.Transaction;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/**
 * Formats the date of a Transaction as yyyy-MM-dd for the GraphQL response.
 */
@Controller
public class TransactionFieldResolver {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @SchemaMapping(typeName = "Transaction", field = "date")
    public String date(Transaction transaction) {
        if (transaction.getDate() == null) {
            return null;
        }
        // java.sql.Date.toInstant() throws UnsupportedOperationException, ofEpochMilli is safe for both types
        return FORMAT.format(java.time.Instant.ofEpochMilli(transaction.getDate().getTime()).atZone(ZoneId.systemDefault()).toLocalDate());
    }

    /**
     * Exposes the owner account id without serializing the whole account
     * (which would create a cycle).
     */
    @SchemaMapping(typeName = "Transaction", field = "compteId")
    public Long compteId(Transaction transaction) {
        return transaction.getCompte() != null ? transaction.getCompte().getId() : null;
    }
}