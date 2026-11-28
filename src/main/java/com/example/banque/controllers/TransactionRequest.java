package com.example.banque.controllers;

import com.example.banque.entities.TypeTransaction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Input type for the addTransaction mutation (GraphQL input TransactionRequest).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionRequest {

    private Long compteId;

    private Double montant;

    private String date;

    private TypeTransaction type;
}