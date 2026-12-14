package com.mutuelle.api;

import com.mutuelle.api.dto.CreateMembreRequest;
import com.mutuelle.api.entity.Membre;
import com.mutuelle.api.entity.ParametresGeneraux;
import com.mutuelle.api.repository.ExerciceRepository;
import com.mutuelle.api.repository.MembreRepository;
import com.mutuelle.api.repository.ParametresGenerauxRepository;
import com.mutuelle.api.repository.PretRepository;
import com.mutuelle.api.repository.RemboursementRepository;
import com.mutuelle.api.repository.SortieRepository;
import com.mutuelle.api.repository.VersementRepository;
import com.mutuelle.api.service.ExerciceService;
import com.mutuelle.api.service.MembreService;
import com.mutuelle.api.service.VersementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.open-in-view=false")
class VersementControllerTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ParametresGenerauxRepository parametresGenerauxRepository;

    @Autowired
    private MembreRepository membreRepository;

    @Autowired
    private VersementRepository versementRepository;

    @Autowired
    private PretRepository pretRepository;

    @Autowired
    private SortieRepository sortieRepository;

    @Autowired
    private RemboursementRepository remboursementRepository;

    @Autowired
    private ExerciceRepository exerciceRepository;

    @Autowired
    private MembreService membreService;

    @Autowired
    private ExerciceService exerciceService;

    @Autowired
    private VersementService versementService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        remboursementRepository.deleteAll();
        pretRepository.deleteAll();
        sortieRepository.deleteAll();
        versementRepository.deleteAll();
        membreRepository.deleteAll();
        parametresGenerauxRepository.deleteAll();
        exerciceRepository.deleteAll();

        ParametresGeneraux params = ParametresGeneraux.builder()
                .montantInscription(new BigDecimal("50000.00"))
                .mensualiteRenflouement(new BigDecimal("45000.00"))
                .nbMoisRenflouement(12)
                .complementRenflouement(new BigDecimal("60000.00"))
                .forfaitRenflouement(new BigDecimal("150000.00"))
                .montantSolidarite(new BigDecimal("150000.00"))
                .tauxInteretEmprunts(new BigDecimal("0.0300"))
                .montantPenaliteRetard(new BigDecimal("15000.00"))
                .facteurEmprunt(5)
                .caisseInscriptions(BigDecimal.ZERO)
                .caisseSolidarites(BigDecimal.ZERO)
                .caisseEpargnes(BigDecimal.ZERO)
                .singletonGuard((byte) 1)
                .build();
        parametresGenerauxRepository.save(params);
    }

    @Test
    // Le serveur vérifie les rôles : on fait l'appel en tant que trésorier (membre du bureau)
    @WithMockUser(roles = {"BUREAU", "TRESORIER"})
    void testGetVersementsWithOpenInViewFalseSerializesMembre() throws Exception {
        Membre membre = membreService.enregistrerMembre(CreateMembreRequest.builder()
                .nom("DJOTIO")
                .prenom("Thomas")
                .couriel("thomas.djotio@univ-yaounde1.cm")
                .telephone("694554537")
                .inscriptionPayee(false)
                .build());
        exerciceService.ouvrirExercice(false);
        versementService.demanderSolidarite(membre.getId(), new BigDecimal("50000.00"));

        mockMvc.perform(get("/api/versements").param("raison", "solidarite"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].raison").value("solidarite"))
                .andExpect(jsonPath("$[0].membre.nom").value("DJOTIO"))
                .andExpect(jsonPath("$[0].membre.prenom").value("Thomas"))
                .andExpect(jsonPath("$[0].membre.couriel").value("thomas.djotio@univ-yaounde1.cm"));

        mockMvc.perform(get("/api/versements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membre.nom").value("DJOTIO"));

        mockMvc.perform(get("/api/versements/en-attente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membre.nom").value("DJOTIO"));

        mockMvc.perform(get("/api/versements/membre/{membreId}", membre.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membre.nom").value("DJOTIO"));

        mockMvc.perform(get("/api/versements/membre/{membreId}", membre.getId()).param("raison", "solidarite"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membre.nom").value("DJOTIO"));
    }
}
