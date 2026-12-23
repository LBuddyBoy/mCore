package dev.minechase.core.client.vote;

import retrofit2.Response;
import retrofit2.http.POST;
import retrofit2.http.Query;

import java.util.concurrent.CompletableFuture;

public interface VoteService {

    @POST("api/internal/votes")
    CompletableFuture<Response<String>> addVote(@Query("address") String address);

}
