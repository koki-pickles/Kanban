package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.model.Utilisateur;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public record ChargeUtilisateur
        (String nom,
         long nombreDeTaches) {
}
