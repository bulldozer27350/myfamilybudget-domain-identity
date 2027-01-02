package com.moe.myfamilybudget.domain.identity.api;

/**
 * Rôle applicatif d'un utilisateur MFB (ID-001).
 *
 * <p>{@code ADMIN} donne accès aux fonctionnalités d'administration transverses (futur tableau de
 * bord d'observabilité notamment : logs, événements de sécurité de tous les Workspaces). Un
 * utilisateur ne peut jamais s'auto-promouvoir : le rôle n'est modifiable par aucun endpoint public,
 * uniquement par la promotion de démarrage pilotée par la configuration serveur (voir
 * {@code AdminBootstrapRunner} côté {@code MyFamilyBudget}/{@code bootstrap}).
 */
public enum UserRole {
    USER,
    ADMIN
}
