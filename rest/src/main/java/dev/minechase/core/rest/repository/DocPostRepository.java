package dev.minechase.core.rest.repository;

import dev.minechase.core.rest.model.Account;
import dev.minechase.core.rest.model.DocPost;
import dev.minechase.core.rest.model.Post;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@Repository
public interface DocPostRepository extends MongoRepository<DocPost, String> {

    List<DocPost> findByCategoryId(ObjectId categoryId); // optional filter

}
