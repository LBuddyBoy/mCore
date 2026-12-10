package dev.minechase.core.rest.controller.docs;

import dev.minechase.core.rest.model.DocPost;
import dev.minechase.core.rest.model.DocsCategory;
import dev.minechase.core.rest.model.PostCategory;
import dev.minechase.core.rest.model.dto.docs.DocCategoryDTO;
import dev.minechase.core.rest.model.dto.forums.PostCategoryDTO;
import dev.minechase.core.rest.service.docs.DocCategoryService;
import dev.minechase.core.rest.service.docs.DocPostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/21/2025
 */

@RestController
@RequestMapping("/api/docs/categories")
@RequiredArgsConstructor
public class DocsCategoryController {

    private final DocCategoryService categoryService;
    private final DocPostService postService;

    @GetMapping
    public List<DocCategoryDTO> categories() {
        return this.categoryService.getCategories().stream().map(DocCategoryDTO::new).collect(Collectors.toList());
    }

    @PostMapping
    public ResponseEntity<String> createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        DocsCategory category = new DocsCategory(request.title,

                this.postService.getAllPosts().size() + this.categoryService.getCategories().size());

        this.categoryService.createCategory(category);

        return ResponseEntity.ok("Successfully created a new category.");
    }

    @PutMapping("/weights")
    public ResponseEntity<String> editWeights(@RequestBody @Valid EditWeightRequest request) {
        this.categoryService.saveCategories(request.items.stream().map(item -> {
            DocsCategory category = this.categoryService.getCategoryById(item.id);
            category.setWeight(item.weight);
            return category;
        }).toList());

        return ResponseEntity.ok("Updated all requested items.");
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocCategoryDTO> getById(@PathVariable String id) {
        DocsCategory category = this.categoryService.getCategoryById(id);

        if (category == null) return ResponseEntity.notFound().build();

        return ResponseEntity.ok(new DocCategoryDTO(category));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteById(@PathVariable String id) {
        DocsCategory category = this.categoryService.getCategoryById(id);

        if (category == null) return ResponseEntity.notFound().build();

        for (DocPost post : this.postService.getPostsByCategory(id)) {
            this.postService.deletePost(post.getId().toHexString());
        }

        this.categoryService.deleteCategory(id);

        return ResponseEntity.ok("Successfully deleted the category.");
    }

    public record CreateCategoryRequest(String title) {}
    public record EditWeightRequest(List<EditWeightItem> items) {}
    public record EditWeightItem(String id, int weight) {}

}