package com.Krikbuzz.demo.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class AskController {
    public record AskRequest(@NotBlank @Size(max = 200) String question) {}

    private final AskService service;

    public AskController(AskService service) {
        this.service = service;
    }

    @PostMapping("/api/matches/{id}/ask")
    public Map<String, String> ask(@PathVariable String id, @Valid @RequestBody AskRequest r) {
        return Map.of("answer", service.ask(id, r.question()));
    }
}