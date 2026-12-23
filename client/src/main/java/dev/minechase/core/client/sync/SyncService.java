package dev.minechase.core.client.sync;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Backend routes for account links and sync codes. {@code service} is "discord" or "website".
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings. Lookups answer {@code {"values": [...]}},
 * which is empty if there is no match.
 */
public interface SyncService {

    @GET("api/internal/sync/{service}/links")
    CompletableFuture<Response<String>> findByPlayer(@Path("service") String service, @Query("player") String player);

    @GET("api/internal/sync/{service}/links")
    CompletableFuture<Response<String>> findByAccount(@Path("service") String service, @Query("account") String account);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/sync/{service}/links/{player}")
    CompletableFuture<Response<String>> save(@Path("service") String service, @Path("player") String player, @Body String link);

    @DELETE("api/internal/sync/{service}/links/{player}")
    CompletableFuture<Response<String>> delete(@Path("service") String service, @Path("player") String player);

    @POST("api/internal/sync/{service}/codes")
    CompletableFuture<Response<String>> createCode(@Path("service") String service, @Query("player") String player);

    @GET("api/internal/sync/{service}/codes")
    CompletableFuture<Response<String>> findCode(@Path("service") String service, @Query("code") int code);

    @DELETE("api/internal/sync/{service}/codes/{code}")
    CompletableFuture<Response<String>> deleteCode(@Path("service") String service, @Path("code") int code, @Query("player") String player);

}
