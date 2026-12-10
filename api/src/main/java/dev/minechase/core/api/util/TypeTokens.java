package dev.minechase.core.api.util;

import com.google.gson.reflect.TypeToken;
import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.grant.model.Grant;
import dev.minechase.core.api.iphistory.model.HistoricalIP;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.season.model.SeasonStatistic;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TypeTokens {

    public static final TypeToken<List<UUID>> UUIDS = new TypeToken<>() {
    };
    public static final TypeToken<ScopedPermission> SCOPED_PERMISSION_TYPE_TOKEN = new TypeToken<>() {
    };
    public static final TypeToken<Grant> GRANT_TYPE_TOKEN = new TypeToken<>() {
    };
    public static final TypeToken<Punishment> PUNISHMENT_TYPE_TOKEN = new TypeToken<>() {
    };
    public static final TypeToken<HistoricalIP> HISTORICAL_IP_TYPE_TOKEN = new TypeToken<>() {
    };
    public static final TypeToken<Map<String, SeasonStatistic>> SEASON_STATISTIC_TOKEN = new TypeToken<>() {
    };

}
