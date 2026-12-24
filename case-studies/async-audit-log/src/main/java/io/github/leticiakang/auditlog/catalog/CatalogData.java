package io.github.leticiakang.auditlog.catalog;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CatalogData {

    private static final List<Item> ITEMS = List.of(
            new Item("Notebook", "stationery"),
            new Item("Spring Guide", "books")
    );

    public List<Item> findAll() {
        return ITEMS;
    }

    public int count() {
        return ITEMS.size();
    }

    public List<String> findCategories() {
        return ITEMS.stream().map(Item::category).distinct().sorted().toList();
    }

    public record Item(String name, String category) {
    }
}
