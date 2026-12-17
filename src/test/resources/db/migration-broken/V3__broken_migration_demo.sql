-- V3_BROKEN: Migration intentionnellement défectueuse pour démontrer le blocage CI
-- Cette migration contient une erreur SQL volontaire (colonne inexistante)
-- Elle provoque l'échec de Flyway et bloque le pipeline Jenkins

ALTER TABLE build_submissions ADD COLUMN colonne_inexistante_ERREUR REFERENCES table_qui_nexiste_pas(id);
