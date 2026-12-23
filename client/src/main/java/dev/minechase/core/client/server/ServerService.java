package dev.minechase.core.client.server;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Backend routes for the server list. Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings.
 */
public interface ServerService {

    @GET("api/internal/servers")
    CompletableFuture<Response<String>> findAll();

    @Headers("Content-Type: application/json")
    @PUT("api/internal/servers/{name}")
    CompletableFuture<Response<String>> save(@Path("name") String name, @Body String server);

    @PUT("api/internal/servers/{name}/queue-paused")
    CompletableFuture<Response<String>> setQueuePaused(@Path("name") String name, @Query("paused") boolean paused);

    @DELETE("api/internal/servers/{name}")
    CompletableFuture<Response<String>> delete(@Path("name") String name);

}
