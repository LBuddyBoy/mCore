package dev.minechase.core.client.iphistory;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings: one entry, or {@code {"values": [...]}} for lists.
 */
public interface IPHistoryService {

    @GET("api/internal/ip-history/{player}")
    CompletableFuture<Response<String>> findAll(@Path("player") String player);

    @POST("api/internal/ip-history/{player}/logins")
    CompletableFuture<Response<String>> addLogin(@Path("player") String player, @Query("ip") String ipAddress, @Query("at") long loginAt, @Query("changed") boolean changed);

    @GET("api/internal/ip-history/{player}/alts")
    CompletableFuture<Response<String>> findAlts(@Path("player") String player, @Query("ip") String ipAddress);

}
