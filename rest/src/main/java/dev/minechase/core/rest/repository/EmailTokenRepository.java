package dev.minechase.core.rest.repository;

import dev.minechase.core.rest.model.EmailToken;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/15/2025
 */

@Repository
public interface EmailTokenRepository extends MongoRepository<EmailToken, String> {

    EmailToken findByToken(String token);
    void deleteByToken(String token);

}
