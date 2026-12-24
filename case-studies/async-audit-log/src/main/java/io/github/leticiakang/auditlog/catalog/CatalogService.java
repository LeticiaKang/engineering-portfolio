package io.github.leticiakang.auditlog.catalog;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {

    private final CatalogData catalogData;

    public CatalogService(CatalogData catalogData) {
        this.catalogData = catalogData;
    }

    public CatalogResult list() {
        return new CatalogResult(
                catalogData.findAll(),
                catalogData.count(),
                catalogData.findCategories()
        );
    }

    public record CatalogResult(List<CatalogData.Item> items, int count, List<String> categories) {
    }
}
