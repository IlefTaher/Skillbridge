package com.skillbridge;
import com.skillbridge.entity.Category;
import com.skillbridge.entity.Role;
import com.skillbridge.entity.Skill;
import com.skillbridge.repository.CategoryRepository;
import com.skillbridge.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class CatalogIntegrationTest extends AbstractIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired CategoryRepository categoryRepository;
    @Autowired SkillRepository skillRepository;
    // ------------------------------------------------------------------
    // R-CAT-05 : lecture publique
    // ------------------------------------------------------------------
    @Test
    void lectureDesCategories_sansJeton() throws Exception {
        mvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Backend')]").exists());
    }
    @Test
    void lectureDesCompetences_sansJeton() throws Exception {
        mvc.perform(get("/api/v1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Java')]").exists())
                .andExpect(jsonPath("$[0].categoryName").exists());
    }
    @Test
    void filtreSurUneCategorieInconnue_renvoieUneListeVide() throws Exception {
        mvc.perform(get("/api/v1/skills").param("categoryId", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
    // ------------------------------------------------------------------
    // R-CAT-05 : écriture réservée à l'Admin
    // ------------------------------------------------------------------
    @Test
    void ecriture_sansJeton_401() throws Exception {
        postCategory(null, unique("Cat")).andExpect(status().isUnauthorized());
    }
    @Test
    void ecriture_parUnStudent_403() throws Exception {
        postCategory(bearerFor(Role.STUDENT), unique("Cat"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
    @Test
    void ecriture_parUnMentor_403() throws Exception {
        postCategory(bearerFor(Role.MENTOR), unique("Cat")).andExpect(status().isForbidden());
    }
    @Test
    void ecriture_parUnAdmin_201() throws Exception {
        String name = unique("Cat");
        postCategory(bearerFor(Role.ADMIN), name)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value(name));
    }
    // ------------------------------------------------------------------
    // R-CAT-01 / R-CAT-02 : noms uniques
    // ------------------------------------------------------------------
    @Test
    void doublonDeCategorie_409_memeEnChangeantLaCasse() throws Exception {
        String name = unique("Cloud");
        newCategory(name);
        postCategory(bearerFor(Role.ADMIN), name.toUpperCase())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }
    @Test
    void doublonDeCompetence_409() throws Exception {
        Category category = newCategory(unique("Cat"));
        String skillName = unique("Skill");
        newSkill(skillName, category);
        postSkill(bearerFor(Role.ADMIN), skillName.toLowerCase(), category.getId())
                .andExpect(status().isConflict());
    }
    // ------------------------------------------------------------------
    // R-CAT-03 : une compétence appartient à une catégorie existante
    // ------------------------------------------------------------------
    @Test
    void competenceSansCategorie_400() throws Exception {
        mvc.perform(post("/api/v1/admin/skills")
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + unique("Skill") + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
    @Test
    void competenceAvecCategorieInconnue_404() throws Exception {
        postSkill(bearerFor(Role.ADMIN), unique("Skill"), 999999L)
                .andExpect(status().isNotFound());
    }
    // ------------------------------------------------------------------
    // R-CAT-04 : suppression d'une catégorie non vide
    // ------------------------------------------------------------------
    @Test
    void suppressionDUneCategorieNonVide_409() throws Exception {
        Long backendId = categoryId("Backend");   // contient Java, Spring Boot... (V20)
        mvc.perform(delete("/api/v1/admin/categories/" + backendId)
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(Role.ADMIN)))
                .andExpect(status().isConflict());
    }
    @Test
    void suppressionDUneCategorieVide_204() throws Exception {
        Category vide = newCategory(unique("Vide"));
        String admin = bearerFor(Role.ADMIN);
        mvc.perform(delete("/api/v1/admin/categories/" +
                        vide.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        // une deuxième suppression : elle n'existe plus
        mvc.perform(delete("/api/v1/admin/categories/" +
                        vide.getId()).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
    }
    // ------------------------------------------------------------------
    // R-CAT-07 : le Mentor gère ses compétences
    // ------------------------------------------------------------------
    @Test
    void mentor_ajouteListeEtRetireUneCompetence() throws Exception {
        String mentor = bearerFor(Role.MENTOR);
        Long javaId = skillId("Java");
        mvc.perform(post("/api/v1/mentor/skills/" + javaId).header(HttpHeaders.AUTHORIZATION,
                        mentor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Java"));
        mvc.perform(get("/api/v1/mentor/skills").header(HttpHeaders.AUTHORIZATION, mentor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Java')]").exists());
        // doublon : 409
        mvc.perform(post("/api/v1/mentor/skills/" + javaId).header(HttpHeaders.AUTHORIZATION,
                        mentor))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/mentor/skills/" + javaId).header(HttpHeaders.AUTHORIZATION,
                        mentor))
                .andExpect(status().isNoContent());
        // il ne l'a plus : 404
        mvc.perform(delete("/api/v1/mentor/skills/" + javaId).header(HttpHeaders.AUTHORIZATION,
                        mentor))
                .andExpect(status().isNotFound());
    }
    @Test
    void mentor_ajouteUneCompetenceInconnue_404() throws Exception {
        mvc.perform(post("/api/v1/mentor/skills/999999").header(HttpHeaders.AUTHORIZATION,
                        bearerFor(Role.MENTOR)))
                .andExpect(status().isNotFound());
    }
    @Test
    void unStudent_neGerePasDeCompetences_403() throws Exception {
        mvc.perform(post("/api/v1/mentor/skills/" + skillId("Java"))
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(Role.STUDENT)))
                .andExpect(status().isForbidden());
    }
    // ------------------------------------------------------------------
    // R-CAT-06 : une compétence utilisée par un Mentor ne se supprime pas
    // ------------------------------------------------------------------
    @Test
    void competenceUtiliseeParUnMentor_nePeutPasEtreSupprimee_409() throws Exception {
        Category category = newCategory(unique("Cat"));
        Skill skill = newSkill(unique("Skill"), category);
        String mentor = bearerFor(Role.MENTOR);
        mvc.perform(post("/api/v1/mentor/skills/" +
                        skill.getId()).header(HttpHeaders.AUTHORIZATION, mentor))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/v1/admin/skills/" + skill.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerFor(Role.ADMIN)))
                .andExpect(status().isConflict());
    }
    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------
    private ResultActions postCategory(String bearer, String name) throws Exception {
        var request = post("/api/v1/admin/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}");
        if (bearer != null) {
            request.header(HttpHeaders.AUTHORIZATION, bearer);
        }
        return mvc.perform(request);
    }
    private ResultActions postSkill(String bearer, String name, Long categoryId) throws Exception {
        return mvc.perform(post("/api/v1/admin/skills")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"categoryId\":" + categoryId + "}"));
    }
    private static String unique(String base) {
        return base + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
    private Category newCategory(String name) {
        Category category = new Category();
        category.setName(name);
        return categoryRepository.save(category);
    }
    private Skill newSkill(String name, Category category) {
        Skill skill = new Skill();
        skill.setName(name);
        skill.setCategory(category);
        return skillRepository.save(skill);
    }
    private Long categoryId(String name) {
        return categoryRepository.findAll().stream()
                .filter(c -> c.getName().equals(name)).findFirst().orElseThrow().getId();
    }
    private Long skillId(String name) {
        return skillRepository.findAll().stream()
                .filter(s -> s.getName().equals(name)).findFirst().orElseThrow().getId();
    }
}