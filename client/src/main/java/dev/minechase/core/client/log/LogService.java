package dev.minechase.core.client.log;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings: a log's document,
 * or {@code {"values": [...]}} for search results.
 */
public interface LogService {

    /**
     * Retrofit leaves out parameters that are null.
     */
    @GET("api/internal/logs")
    CompletableFuture<Response<String>> find(@Query("target") String target, @Query("sender") String sender, @Query("server") String server,
                                             @Query("type") String type, @Query("before") Long before, @Query("beforeId") String beforeId,
                                             @Query("limit") int limit);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/logs/{id}")
    CompletableFuture<Response<String>> save(@Path("id") String id, @Body String log);

    @DELETE("api/internal/logs/{id}")
    CompletableFuture<Response<String>> delete(@Path("id") String id);

    @DELETE("api/internal/logs")
    CompletableFuture<Response<String>> deleteAll(@Query("type") String type);

}
