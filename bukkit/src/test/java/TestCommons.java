import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.ICommonsAPI;
import dev.lbuddyboy.commons.api.SimpleCommonsAPI;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import lombok.Getter;

@Getter
public class TestCommons extends SimpleCommonsAPI {
    public TestCommons() {
        super(new RedisHandler("Commons|Global",
                0,
                0,
                "localhost",
                6379,
                ""
        ), new UUIDCache());

        CommonsAPI.start(this);
    }

}
