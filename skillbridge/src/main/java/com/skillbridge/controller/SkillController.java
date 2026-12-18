package com.skillbridge.controller;

import com.skillbridge.dtos.SkillRequestDTO;
import com.skillbridge.dtos.SkillResponseDTO;
import com.skillbridge.services.SkillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    // POST /api/skills   body : { "name": "Java", "categoryId": 1 }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SkillResponseDTO createSkill(@Valid @RequestBody SkillRequestDTO request) {
        return skillService.create(request);
    }

    // GET /api/skills
    @GetMapping
    public List<SkillResponseDTO> getAllSkills() {
        return skillService.getAll();
    }

    // GET /api/skills/{id}
    @GetMapping("/{id}")
    public SkillResponseDTO getSkillById(@PathVariable Long id) {
        return skillService.getById(id);
    }

    // GET /api/skills/by-category/{categoryId}
    @GetMapping("/by-category/{categoryId}")
    public List<SkillResponseDTO> getSkillsByCategory(@PathVariable Long categoryId) {
        return skillService.getByCategory(categoryId);
    }

    // GET /api/skills/search?name=java
    @GetMapping("/search")
    public List<SkillResponseDTO> searchSkills(@RequestParam String name) {
        return skillService.search(name);
    }

    // PUT /api/skills/{id}   body : { "name": "Java", "categoryId": 1 }
    @PutMapping("/{id}")
    public SkillResponseDTO updateSkill(@PathVariable Long id,
                                        @Valid @RequestBody SkillRequestDTO request) {
        return skillService.update(id, request);
    }

    // DELETE /api/skills/{id}
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSkill(@PathVariable Long id) {
        skillService.delete(id);
    }
}