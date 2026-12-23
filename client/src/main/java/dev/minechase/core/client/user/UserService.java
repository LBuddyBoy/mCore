package dev.minechase.core.client.user;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings.
 */
public interface UserService {

    /**
     * Retrofit leaves out the name if it is null.
     */
    @POST("api/internal/users/{player}/load")
    CompletableFuture<Response<String>> load(@Path("player") String player, @Query("name") String name);

    @Headers("Content-Type: application/json")
    @PATCH("api/internal/users/{player}")
    CompletableFuture<Response<String>> save(@Path("player") String player, @Query("name") String name, @Body String changes);

}
