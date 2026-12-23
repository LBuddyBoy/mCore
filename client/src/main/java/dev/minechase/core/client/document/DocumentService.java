package dev.minechase.core.client.document;

import retrofit2.Response;
import retrofit2.http.*;

import java.util.concurrent.CompletableFuture;

/**
 * Backend routes for ranks, tags, kill tags, prefixes and reports, which all work the same way.
 * {@code kind} is the system's part of the URL, e.g. "kill-tags". Bodies are {@link dev.minechase.core.api.backend.BackendJson} strings:
 * one document, or {@code {"values": [...]}} for the full list.
 */
public interface DocumentService {

    @GET("api/internal/{kind}")
    CompletableFuture<Response<String>> findAll(@Path("kind") String kind);

    @GET("api/internal/{kind}/{id}")
    CompletableFuture<Response<String>> find(@Path("kind") String kind, @Path("id") String id);

    @Headers("Content-Type: application/json")
    @PUT("api/internal/{kind}/{id}")
    CompletableFuture<Response<String>> save(@Path("kind") String kind, @Path("id") String id, @Body String value);

    @DELETE("api/internal/{kind}/{id}")
    CompletableFuture<Response<String>> delete(@Path("kind") String kind, @Path("id") String id);

}
