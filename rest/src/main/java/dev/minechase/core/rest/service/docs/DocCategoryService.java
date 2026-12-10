package dev.minechase.core.rest.service.docs;

import dev.minechase.core.rest.model.DocsCategory;
import dev.minechase.core.rest.model.PostCategory;
import dev.minechase.core.rest.repository.DocsCategoryRepository;
import dev.minechase.core.rest.repository.PostCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/21/2025
 */

@Service
@RequiredArgsConstructor
public class DocCategoryService {

    private final DocsCategoryRepository categoryRepository;

    public void createCategory(DocsCategory category) {
        this.categoryRepository.save(category);
    }

    public void saveCategories(List<DocsCategory> categories) {
        this.categoryRepository.saveAll(categories);
    }

    public void deleteCategory(String id) {
        this.categoryRepository.deleteById(id);
    }

    public DocsCategory getCategoryById(String id) {
        return this.categoryRepository.findById(id).orElse(null);
    }

    public List<DocsCategory> getCategories() {
        return this.categoryRepository.findAll();
    }

}
