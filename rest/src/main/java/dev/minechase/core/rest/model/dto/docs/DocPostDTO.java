package dev.minechase.core.rest.model.dto.docs;

import dev.minechase.core.rest.model.DocPost;
import dev.minechase.core.rest.model.Post;
import dev.minechase.core.rest.model.dto.AccountDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@NoArgsConstructor
@Data
public class DocPostDTO {

    private String id;

    private String title;
    private String content;
    private String categoryId;
    private long createdAt;
    private int weight;

    public DocPostDTO(DocPost post) {
        this.id = post.getId().toHexString();
        this.title = post.getTitle();
        this.content = post.getContent();
        if (post.getCategoryId() != null) {
            this.categoryId = post.getCategoryId().toHexString();
        }
        this.createdAt = post.getCreatedAt();
        this.weight = post.getWeight();
    }

}
