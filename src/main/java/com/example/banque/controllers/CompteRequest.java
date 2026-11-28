package com.example.banque.controllers;

import com.example.banque.entities.Compte;
import com.example.banque.entities.TypeCompte;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Input type for the saveCompte mutation (GraphQL input CompteRequest).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompteRequest {

    private Double solde;

    private String dateCreation;

    private TypeCompte type;
}