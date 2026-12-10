package dev.minechase.core.api.leaderboard.model.impl;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.leaderboard.model.ILeaderboard;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class UUIDIntegerLeaderboard implements ILeaderboard<UUID, Integer> {

    private final String id, name, holderId;

}
