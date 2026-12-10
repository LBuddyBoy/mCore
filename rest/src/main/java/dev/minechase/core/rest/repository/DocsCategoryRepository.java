package dev.minechase.core.rest.repository;

import dev.minechase.core.rest.model.DocsCategory;
import dev.minechase.core.rest.model.PostCategory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/20/2025
 */

@Repository
public interface DocsCategoryRepository extends MongoRepository<DocsCategory, String> {



}
