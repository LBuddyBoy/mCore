package dev.minechase.core.client;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.scalars.ScalarsConverterFactory;

import java.time.Duration;

/**
 * One shared HTTP client for the mCore backend API.
 * <p>
 * Every request carries the server's API key ({@code X-Api-Key}) and name ({@code X-Server-Name}).
 * Service methods return {@link java.util.concurrent.CompletableFuture}s that complete on OkHttp's threads,
 * so never wait on them from the main thread.
 */
public final class BackendClient {

    /**
     * What logs call the backend, e.g. "Loaded 5 tags from the backend API."
     */
    public static final String SOURCE = "the backend API";

    public static final String API_KEY_HEADER = "X-Api-Key";
    public static final String SERVER_NAME_HEADER = "X-Server-Name";

    private final OkHttpClient httpClient;
    private final Retrofit retrofit;

    public BackendClient(String baseUrl, String apiKey, String serverName) {
        if (baseUrl == null || baseUrl.isBlank()) throw new IllegalArgumentException("backend.url is not set");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalArgumentException("backend.api-key is not set");

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(5))
                .writeTimeout(Duration.ofSeconds(5))
                .callTimeout(Duration.ofSeconds(10))
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header(API_KEY_HEADER, apiKey)
                        .header(SERVER_NAME_HEADER, serverName == null ? "unknown" : serverName)
                        .build()))
                .build();

        this.retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl.endsWith("/") ? baseUrl : baseUrl + "/")
                .client(this.httpClient)
                .addConverterFactory(ScalarsConverterFactory.create())
                .build();
    }

    public <T> T create(Class<T> service) {
        return this.retrofit.create(service);
    }

    /**
     * Stops OkHttp's threads. Call when the plugin disables.
     */
    public void shutdown() {
        this.httpClient.dispatcher().executorService().shutdown();
        this.httpClient.connectionPool().evictAll();
    }

}
