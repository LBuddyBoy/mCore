package dev.minechase.core.rest.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@Document(collection = "DocPosts")
@NoArgsConstructor
@Data
public class DocPost {

    @Id
    private ObjectId id;

    private String title;
    private String content;

    private ObjectId categoryId;
    private long createdAt;
    private int weight;

    public DocPost(String title, String content, ObjectId categoryId, int weight) {
        this.title = title;
        this.content = content;
        this.categoryId = categoryId;
        this.createdAt = System.currentTimeMillis();
        this.weight = weight;
    }

}
