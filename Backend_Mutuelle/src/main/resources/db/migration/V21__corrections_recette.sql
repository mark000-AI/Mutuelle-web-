-- Corrections issues de la recette du 11 décembre 2026.

-- 1. Le refus d'un remboursement par le trésorier (statut 'refuse_tr') était bloqué par la base.
ALTER TABLE remboursements DROP CHECK chk_remboursements_statut;
ALTER TABLE remboursements ADD CONSTRAINT chk_remboursements_statut
    CHECK (statut IN ('en_attente_tr', 'valide_tr', 'refuse_tr'));

-- 18. Un refus du SG a maintenant son propre statut (le trésorier n'intervient pas).
ALTER TABLE sorties DROP CHECK chk_sorties_statut;
ALTER TABLE sorties ADD CONSTRAINT chk_sorties_statut CHECK (statut IN (
    'en_attente_secretaire_general',
    'en_attente_tresorier',
    'accepte_par_sg_refuse_par_tr',
    'accepte_par_sg_accepte_par_tr',
    'refuse_par_sg_accepte_par_tr',
    'refuse_par_sg_refuse_par_tr',
    'refuse_par_sg',
    'recue_par_membre'
));
UPDATE sorties SET statut = 'refuse_par_sg' WHERE statut = 'refuse_par_sg_refuse_par_tr';

-- 8. Une pénalité de retard ne s'applique qu'une fois par emprunt.
ALTER TABLE prets ADD COLUMN penalite_appliquee BOOLEAN NOT NULL DEFAULT FALSE;

-- 2. Un membre qui ne doit rien en solidarité est à jour de sa solidarité.
UPDATE membres SET solidarite_payee = TRUE
WHERE dette_solidarite = 0 AND solidarite_payee = FALSE;

-- Membres créés avant la correction : inscription « non payée » mais dette à 0.
UPDATE membres SET dette_inscription = (SELECT montant_inscription FROM parametres_generaux LIMIT 1)
WHERE inscription_payee = FALSE AND dette_inscription = 0;
