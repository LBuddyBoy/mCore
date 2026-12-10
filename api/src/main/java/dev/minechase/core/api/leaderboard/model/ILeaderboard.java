package dev.minechase.core.api.leaderboard.model;

import dev.minechase.core.api.CoreAPI;

public interface ILeaderboard<K, V> {

    String getId();
    String getName();
    String getHolderId();

//    default ILeaderboardHolder getHolder() {
//        return CoreAPI.getInstance().getLeaderboardHandler().getHolders().get(this.getHolderId());
//    }

    default String getRedisKey() {
        return "lb:" + this.getHolderId() + ":" + this.getName();
    }

    default void updateEntry(K key, V value) {
        CoreAPI.getInstance().getRedisHandler().executeBackendCommand(redis -> {
            redis.hset(this.getRedisKey(), key.toString(), String.valueOf(value));
            return null;
        });
    }

}
