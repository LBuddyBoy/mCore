package dev.minechase.core.client.season;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Backend routes for season data. {@code kind} is "season-vaults" or "season-wrapped".
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings: one value, or {@code {"values": [...]}} for lists.
 */
public interface SeasonService {

    /**
     * Retrofit leaves out what is null. With neither, this lists everything.
     */
    @GET("api/internal/{kind}")
    CompletableFuture<Response<String>> find(@Path("kind") String kind, @Query("owner") String owner, @Query("key") String key);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/{kind}")
    CompletableFuture<Response<String>> save(@Path("kind") String kind, @Body String value);

    @DELETE("api/internal/{kind}")
    CompletableFuture<Response<String>> delete(@Path("kind") String kind, @Query("owner") String owner, @Query("key") String key);

}
