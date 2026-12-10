import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.ICommonsAPI;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import lombok.Getter;

@Getter
public class TestCommons implements ICommonsAPI {

    private final RedisHandler redisHandler;
    private final UUIDCache uuidCache;

    public TestCommons() {
        this.redisHandler = new RedisHandler("Commons|Global",
                0,
                0,
                "localhost",
                6379,
                ""
        );
        this.uuidCache = new UUIDCache();

        CommonsAPI.start(this);
    }

}
