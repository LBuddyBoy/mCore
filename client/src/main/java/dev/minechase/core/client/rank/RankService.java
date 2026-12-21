package dev.minechase.core.client.rank;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings: a rank's document,
 * or {@code {"ranks": [...]}} for the full list.
 */
public interface RankService {

    @GET("api/internal/ranks")
    CompletableFuture<Response<String>> findAll();

    @GET("api/internal/ranks/{id}")
    CompletableFuture<Response<String>> find(@Path("id") String id);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/ranks/{id}")
    CompletableFuture<Response<String>> save(@Path("id") String id, @Body String rank);

    @DELETE("api/internal/ranks/{id}")
    CompletableFuture<Response<String>> delete(@Path("id") String id);

}
