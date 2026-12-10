package dev.minechase.core.rest.service.docs;

import dev.minechase.core.rest.model.Account;
import dev.minechase.core.rest.model.DocPost;
import dev.minechase.core.rest.model.Post;
import dev.minechase.core.rest.model.PostReply;
import dev.minechase.core.rest.repository.DocPostRepository;
import dev.minechase.core.rest.repository.PostReplyRepository;
import dev.minechase.core.rest.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
public class DocPostService {

    private final DocPostRepository repository;

    public void deletePost(String id) {
        this.repository.deleteById(id);
    }

    public DocPost savePost(DocPost post) {
        return this.repository.save(post);
    }
    public List<DocPost> savePosts(List<DocPost> posts) {
        return this.repository.saveAll(posts);
    }

    public DocPost getPostById(String id) {
        return this.repository.findById(id).orElse(null);
    }

    public List<DocPost> getAllPosts() {
        return this.repository.findAll();
    }

    public List<DocPost> getPostsByCategory(String categoryId) {
        return this.repository.findByCategoryId(new ObjectId(categoryId));
    }

}
