# Silo Identité (`myfamilybudget-domain-identity`)

Dépôt satellite autonome portant l'identité, les comptes utilisateurs, les Workspaces,
les sessions, les invitations et le cycle de vie des comptes pour MyFamilyBudget.

## Structure

- **`identity-api`** : contrats purs Java (modèles, ports, interfaces de service), sans Spring ni JPA.
- **`identity-core`** : implémentation métier et persistance JPA autonome (dépend uniquement de `identity-api` et `infra-jpa`).

Aucune dépendance directe vers un autre silo métier (principe D1).

## Build local

```bash
mvn clean verify
```

Pour un build hors ligne lorsque `myfamilybudget-bom` et `infra-jpa` (`0.3.1-SNAPSHOT`) sont déjà installés dans `~/.m2` :

```bash
mvn -o clean compile
```

## Convention de commit

Ce dépôt suit [Conventional Commits](https://www.conventionalcommits.org/fr/) (voir [CONTRIBUTING.md](CONTRIBUTING.md)).
