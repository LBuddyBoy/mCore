package dev.minechase.core.client.player;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Backend routes for grants, permissions, punishments and notes. {@code kind} is the system's part of the URL, e.g. "grants".
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings: one document, or {@code {"values": [...]}} for lists.
 */
public interface PlayerDocumentService {

    @GET("api/internal/{kind}")
    CompletableFuture<Response<String>> findByPlayer(@Path("kind") String kind, @Query("player") String player);

    @GET("api/internal/grants")
    CompletableFuture<Response<String>> findGrantsByRank(@Query("rank") String rank);

    @GET("api/internal/punishments")
    CompletableFuture<Response<String>> findPunishmentsByIp(@Query("ip") String ipAddress);

    /**
     * Retrofit leaves out the type if it is null.
     */
    @GET("api/internal/punishments/not-removed")
    CompletableFuture<Response<String>> findPunishmentsNotRemoved(@Query("type") String type);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/{kind}/{id}")
    CompletableFuture<Response<String>> save(@Path("kind") String kind, @Path("id") String id, @Body String value);

    @Headers("Content-Type: application/json")
    @POST("api/internal/{kind}/{id}/expire")
    CompletableFuture<Response<String>> expire(@Path("kind") String kind, @Path("id") String id, @Body String value);

}
