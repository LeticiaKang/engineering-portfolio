package io.github.leticiakang.auditlog.catalog;

import io.github.leticiakang.auditlog.logging.NoLogging;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/catalog")
    public CatalogService.CatalogResult list() {
        return catalogService.list();
    }

    @NoLogging
    @GetMapping("/api/catalog/options")
    public List<String> options() {
        return List.of("books", "stationery");
    }
}
