package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.PartyType;
import cm.renova.gestion.service.PartyService;
import cm.renova.gestion.web.dto.CatalogDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parties")
@RequiredArgsConstructor
public class PartyController {

    private final PartyService partyService;

    @GetMapping
    public List<CatalogDtos.PartyDto> list(@RequestParam(required = false) PartyType type,
                                           @RequestParam(required = false) String search) {
        return partyService.list(type, search);
    }

    @GetMapping("/{id}")
    public CatalogDtos.PartyDto get(@PathVariable Long id) {
        return partyService.get(id);
    }

    @GetMapping("/{id}/history")
    public CatalogDtos.PartyHistoryDto history(@PathVariable Long id) {
        return partyService.history(id);
    }

    @GetMapping("/receivables")
    public List<CatalogDtos.PartyDto> receivables() {
        return partyService.receivables();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL')")
    public CatalogDtos.PartyDto create(@Valid @RequestBody CatalogDtos.SavePartyRequest request) {
        return partyService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COMMERCIAL')")
    public CatalogDtos.PartyDto update(@PathVariable Long id,
                                       @Valid @RequestBody CatalogDtos.SavePartyRequest request) {
        return partyService.update(id, request);
    }
}
