package dev.minechase.core.rest;

import com.mongodb.client.MongoClient;
import dev.lbuddyboy.commons.api.CommonsAPI;
import dev.lbuddyboy.commons.api.cache.UUIDCache;
import dev.lbuddyboy.commons.api.mongo.MongoHandler;
import dev.lbuddyboy.commons.api.redis.RedisHandler;
import dev.lbuddyboy.commons.api.util.IModule;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.ICoreAPI;
import dev.minechase.core.api.chat.ChatHandler;
import dev.minechase.core.api.grant.GrantHandler;
import dev.minechase.core.api.iphistory.IPHistoryHandler;
import dev.minechase.core.api.log.LogHandler;
import dev.minechase.core.api.note.NoteHandler;
import dev.minechase.core.api.permission.PermissionHandler;
import dev.minechase.core.api.prefix.PrefixHandler;
import dev.minechase.core.api.punishment.PunishmentHandler;
import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.report.ReportHandler;
import dev.minechase.core.api.server.ServerHandler;
import dev.minechase.core.api.server.model.CoreServer;
import dev.minechase.core.api.server.packet.ServerUpdatePacket;
import dev.minechase.core.api.sync.DiscordSyncHandler;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.packet.website.WebsiteSyncCodeUpdatePacket;
import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.user.UserHandler;
import dev.minechase.core.rest.api.SpringServerHandler;
import dev.minechase.core.rest.api.SpringSyncHandler;
import dev.minechase.core.rest.config.AppConfig;
import dev.minechase.core.rest.config.RedisConfig;
import dev.minechase.core.rest.service.AccountService;
import dev.minechase.core.rest.service.MailService;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

@SpringBootApplication
@Getter
@EnableMethodSecurity
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class CoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreApplication.class, args);
    }

    @PreDestroy
    void stopCore() {
        if (CoreImpl.getInstance() != null) CoreImpl.getInstance().unload();
    }

    @Bean
    CommandLineRunner initCore(AccountService accountService, RedisConfig redisConfig, AppConfig config) {
        return args -> {
            try {
                CoreImpl core = new CoreImpl(accountService, config, redisConfig);

                CoreAPI.start(core);
                core.load();
            } catch (Exception e) {
                e.printStackTrace();
            }
            System.out.println("CoreAPI: " + (CoreAPI.getInstance() == null ? "Not Found" : "Found"));
        };
    }

}
