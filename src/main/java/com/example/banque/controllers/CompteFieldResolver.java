package com.example.banque.controllers;

import com.example.banque.entities.Compte;
import com.example.banque.entities.Transaction;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/**
 * Resolves the Compte fields that need special handling.
 *
 * <ul>
 *   <li>dateCreation: the entity holds a java.util.Date while the schema exposes a
 *       String, so it is formatted as yyyy-MM-dd instead of the default toString().</li>
 *   <li>transactions: read from the in-memory collection to avoid a
 *       LazyInitializationException once the JPA session is closed.</li>
 * </ul>
 */
@Controller
public class CompteFieldResolver {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @SchemaMapping(typeName = "Compte", field = "dateCreation")
    public String dateCreation(Compte compte) {
        return format(compte.getDateCreation());
    }

    @SchemaMapping(typeName = "Compte", field = "transactions")
    public List<Transaction> transactions(Compte compte) {
        return compte.getTransactions();
    }

    static String format(Date date) {
        if (date == null) {
            return null;
        }
        // java.sql.Date.toInstant() throws UnsupportedOperationException, ofEpochMilli is safe for both types
        return FORMAT.format(java.time.Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate());
    }
}