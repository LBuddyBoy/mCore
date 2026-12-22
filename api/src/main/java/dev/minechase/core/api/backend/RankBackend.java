package dev.minechase.core.api.backend;

import dev.minechase.core.api.rank.model.Rank;

/**
 * Where ranks are read from and written to when a server does not talk to Mongo itself.
 * <p>
 * The backend saves the rank and then publishes the Redis packet, so implementations only
 * report whether the call worked.
 */
public interface RankBackend extends DocumentBackend<Rank> {

}
