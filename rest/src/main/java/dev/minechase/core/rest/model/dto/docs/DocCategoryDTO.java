package dev.minechase.core.rest.model.dto.docs;

import dev.minechase.core.rest.model.DocsCategory;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@NoArgsConstructor
@Data
public class DocCategoryDTO {

    @Id
    private String id;

    private String title;
    private int weight;

    public DocCategoryDTO(DocsCategory category) {
        this.id = category.getId().toHexString();
        this.title = category.getTitle();
        this.weight = category.getWeight();
    }

}
