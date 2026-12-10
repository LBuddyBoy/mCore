package dev.minechase.core.rest.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.UUID;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "EmailTokens")
public class EmailToken {

    @Id
    private ObjectId id;

    @Indexed(unique = true)
    private String token;

    private String username, email, password;

    @Indexed(expireAfter = "15m") // 15 minutes
    @CreatedDate
    private Date createdAt;

    public EmailToken(String token, String username, String email, String password) {
        this.token = token;
        this.username = username;
        this.email = email;
        this.password = password;
        this.createdAt = new Date();
    }

}
