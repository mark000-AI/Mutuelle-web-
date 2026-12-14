package com.mutuelle.api.service;

import com.mutuelle.api.dto.CreateMembreRequest;
import com.mutuelle.api.entity.Membre;
import com.mutuelle.api.repository.MembreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MembreService {

    private static final Logger log = LoggerFactory.getLogger(MembreService.class);

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private ParametresGenerauxService parametresGenerauxService;

    public List<Membre> getAllMembres() {
        return membreRepository.findAll();
    }

    public Optional<Membre> getMembreById(String id) {
        return membreRepository.findById(id);
    }

    public Optional<Membre> loginMembre(String email, String password) {
        Optional<Membre> membreOpt = membreRepository.findByCouriel(email);
        if (membreOpt.isPresent()) {
            Membre membre = membreOpt.get();
            if (passwordService.matches(password, membre.getMotDePasse())) {
                return Optional.of(membre);
            }
        }
        return Optional.empty();
    }

    public Membre updateMembre(String id, Membre updated) {
        Membre existing = membreRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Membre avec l'id " + id + " n'existe pas"));
        
        existing.setNom(updated.getNom());
        existing.setPrenom(updated.getPrenom());
        existing.setCouriel(updated.getCouriel());
        existing.setTelephone(updated.getTelephone());
        if (updated.getPhoto() != null) {
            existing.setPhoto(updated.getPhoto());
        }
        // Le mot de passe ne se change plus ici : il faut passer par
        // « modifier-mot-de-passe », qui demande l'ancien.

        membreRepository.findByCouriel(existing.getCouriel())
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw new IllegalArgumentException("Un autre membre utilise déjà l'adresse " + existing.getCouriel());
                });

        return membreRepository.save(existing);
    }

    public Membre createMembre(Membre membre) {
        if (membre.getMotDePasse() == null || membre.getMotDePasse().trim().isEmpty()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire pour la création d'un membre");
        }
        membre.setMotDePasse(passwordService.encode(membre.getMotDePasse()));

        if (membre.getDetteInscription() == null) {
            membre.setDetteInscription(java.math.BigDecimal.ZERO);
        }
        if (membre.getDetteSolidarite() == null) {
            membre.setDetteSolidarite(java.math.BigDecimal.ZERO);
        }
        if (membre.getSolidaritePayee() == null) {
            membre.setSolidaritePayee(false);
        }
        if (membre.getInscriptionPayee() == null) {
            membre.setInscriptionPayee(false);
        }

        return membreRepository.save(membre);
    }

    public Membre enregistrerMembre(CreateMembreRequest request) {
        if (membreRepository.findByCouriel(request.getCouriel()).isPresent()) {
            throw new IllegalArgumentException("Un membre avec l'adresse courriel " + request.getCouriel() + " existe déjà");
        }

        boolean isInscriptionPayee = request.getInscriptionPayee() != null ? request.getInscriptionPayee() : false;

        // Un nouveau membre qui n'a pas encore payé doit le montant d'inscription prévu
        // dans les paramètres. Avant, sa dette valait 0 et il ne pouvait pas payer.
        java.math.BigDecimal detteInscription = isInscriptionPayee
                ? java.math.BigDecimal.ZERO
                : parametresGenerauxService.getParametres().getMontantInscription();

        Membre membre = Membre.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .couriel(request.getCouriel())
                .telephone(request.getTelephone())
                .photo(request.getPhoto())
                .compteVerifie(false)
                .inscriptionPayee(isInscriptionPayee)
                .solidaritePayee(true) // aucune dette de solidarité tant qu'aucun exercice ne l'a répartie
                .detteInscription(detteInscription)
                .detteSolidarite(java.math.BigDecimal.ZERO)
                .build();

        String clearPassword = genererMotDePasseProvisoire();
        membre.setMotDePasse(passwordService.encode(clearPassword));

        Membre saved = membreRepository.save(membre);
        saved.setMotDePasseProvisoire(clearPassword);

        log.info("[SG - Enregistrement Membre] Compte créé pour {} (mot de passe provisoire remis au SG)", request.getCouriel());

        return saved;
    }

    private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final java.security.SecureRandom ALEA = new java.security.SecureRandom();

    /** 10 caractères au hasard, sans les caractères faciles à confondre (0/O, 1/l/I). */
    private static String genererMotDePasseProvisoire() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(CARACTERES.charAt(ALEA.nextInt(CARACTERES.length())));
        }
        return sb.toString();
    }

    public Membre modifierMotDePasse(String id, String nouveauMotDePasse) {
        return modifierMotDePasse(id, nouveauMotDePasse, null);
    }

    public Membre modifierMotDePasse(String id, String nouveauMotDePasse, String ancienMotDePasse) {
        Membre existing = membreRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Membre avec l'id " + id + " n'existe pas"));

        if (nouveauMotDePasse == null || nouveauMotDePasse.length() < 8) {
            throw new IllegalArgumentException("Le nouveau mot de passe doit contenir au moins 8 caractères.");
        }

        // L'ancien mot de passe est toujours demandé, même à l'activation
        // (c'est alors le mot de passe provisoire remis par le SG).
        if (ancienMotDePasse == null || ancienMotDePasse.isBlank()
                || !passwordService.matches(ancienMotDePasse, existing.getMotDePasse())) {
            throw new IllegalArgumentException(Boolean.TRUE.equals(existing.getCompteVerifie())
                    ? "L'ancien mot de passe est incorrect"
                    : "Le mot de passe provisoire est incorrect");
        }

        existing.setMotDePasse(passwordService.encode(nouveauMotDePasse));
        existing.setCompteVerifie(true);
        return membreRepository.save(existing);
    }
}
