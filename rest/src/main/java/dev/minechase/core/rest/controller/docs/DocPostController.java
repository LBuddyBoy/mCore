package dev.minechase.core.rest.controller.docs;

import dev.minechase.core.rest.model.DocPost;
import dev.minechase.core.rest.model.dto.docs.DocPostDTO;
import dev.minechase.core.rest.service.docs.DocCategoryService;
import dev.minechase.core.rest.service.docs.DocPostService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/21/2025
 */

@RestController
@RequestMapping("/api/docs/posts")
@RequiredArgsConstructor
public class DocPostController {

    private final DocCategoryService categoryService;
    private final DocPostService postService;

    @GetMapping
    public ResponseEntity<List<DocPostDTO>> getPosts(
            @RequestParam(required = false) String categoryId) {
        if (categoryId != null) {
            return ResponseEntity.ok(this.postService.getPostsByCategory(categoryId).stream().map(DocPostDTO::new).toList());
        }


        return ResponseEntity.ok(this.postService.getAllPosts().stream().map(DocPostDTO::new).toList());
    }

    @PostMapping
    public ResponseEntity<String> createPost(@RequestBody CreatePostRequest request) {
        DocPost post = new DocPost(
                request.title,
                request.content,
                request.categoryId == null || request.categoryId.isEmpty() ? null : new ObjectId(request.categoryId),
                this.categoryService.getCategories().size() + this.postService.getAllPosts().size()
        );
        DocPost created = this.postService.savePost(post);

        return new ResponseEntity<>(created.getId().toHexString(), HttpStatus.CREATED);
    }

    @PutMapping("/weights")
    public ResponseEntity<String> editWeights(@RequestBody @Valid EditWeightRequest request) {
        this.postService.savePosts(request.items.stream().map(item -> {
            DocPost post = this.postService.getPostById(item.id);
            post.setWeight(item.weight);
            return post;
        }).toList());

        return ResponseEntity.ok("Updated all requested items.");
    }

    @PutMapping
    public ResponseEntity<String> editPost(@RequestBody @Valid EditPostRequest request) {
        DocPost post = this.postService.getPostById(request.id);

        if (post == null) return ResponseEntity.notFound().build();

        if (request.categoryId != null) {
            if (request.categoryId.isEmpty()) {
                post.setCategoryId(null);
            } else {
                post.setCategoryId(new ObjectId(request.categoryId));
            }
        }

        if (request.content != null) post.setContent(request.content);
        if (request.title != null) post.setTitle(request.title);

        this.postService.savePost(post);

        return new ResponseEntity<>("Successfully updated that post.", HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocPostDTO> getPost(@PathVariable String id) {
        DocPost post = this.postService.getPostById(id);

        if (post == null) return ResponseEntity.notFound().build();

        return ResponseEntity.ok(new DocPostDTO(post));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePost(@PathVariable String id) {
        DocPost post = this.postService.getPostById(id);

        if (post == null) return ResponseEntity.notFound().build();

        this.postService.deletePost(id);

        return ResponseEntity.ok("Deleted successfully!");
    }

    public record CreatePostRequest(String categoryId, String title, String content) {}
    public record EditPostRequest(@NotBlank String id, String title, String categoryId, String content) {}
    public record EditWeightRequest(List<EditWeightItem> items) {}
    public record EditWeightItem(String id, int weight) {}

}
