package dev.minechase.core.client.chat;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

public interface ChatService {

    /**
     * Body: {@code {"filter": ["word", ...]}}
     */
    @GET("api/internal/chat/filter")
    CompletableFuture<Response<String>> findFilter();

    @Headers("Content-Type: application/json")
    @PUT("api/internal/chat/filter")
    CompletableFuture<Response<String>> saveFilter(@Body String filter);

    @GET("api/internal/chat/settings/{server}")
    CompletableFuture<Response<String>> findSettings(@Path("server") String serverName);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/chat/settings/{server}")
    CompletableFuture<Response<String>> saveSettings(@Path("server") String serverName, @Body String settings);

}
