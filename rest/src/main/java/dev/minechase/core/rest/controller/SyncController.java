package dev.minechase.core.rest.controller;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.sync.model.SyncCode;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import dev.minechase.core.bukkit.packet.PlayerMessagePacket;
import dev.minechase.core.rest.model.Account;
import dev.minechase.core.rest.model.dto.AccountDTO;
import dev.minechase.core.rest.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/21/2025
 */

@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
public class SyncController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<SyncResponse> sync(@AuthenticationPrincipal Jwt jwt, @RequestBody SyncRequest request) {
        if (request.code == null) return codeNotFound();

        WebsiteSyncHandler handler = CoreAPI.getInstance().getWebsiteSyncHandler();

        try {
            SyncCode code = handler.getSyncCode(request.code).get(3, TimeUnit.SECONDS);

            if (code == null) return codeNotFound();

            Account account = this.accountService.getAccountByEmail(jwt.getSubject());

            if (handler.getSyncInformation(code.getPlayerUUID()).get(3, TimeUnit.SECONDS) != null) {
                return ResponseEntity.status(409).body(new SyncResponse(false, "Already synced.", null));
            }

            WebsiteSyncInformation information = new WebsiteSyncInformation(code.getPlayerUUID(), account.getId().toHexString());

            if (!handler.redeemCode(code, information).get(3, TimeUnit.SECONDS)) return codeNotFound();

            account.setMinecraftUUID(code.getPlayerUUID().toString());
            this.accountService.saveAccount(account);

            new PlayerMessagePacket(Arrays.asList(
                    "&aYour account is now synced with " + account.getUsername()
            ), code.getPlayerUUID()).send();

            return ResponseEntity.ok(new SyncResponse(true, "Synced successfully.", account.toDTO()));
        } catch (TimeoutException e) {
            return ResponseEntity.status(503).body(new SyncResponse(false, "Sync timed out. Try again.", null));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(500).body(new SyncResponse(false, "Sync failed.", null));
        } catch (ExecutionException e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(new SyncResponse(false, "Sync failed.", null));
        }
    }

    private static ResponseEntity<SyncResponse> codeNotFound() {
        return ResponseEntity.status(404).body(new SyncResponse(false, "Code not found.", null));
    }

    public record SyncRequest(Integer code) {
    }

    public record SyncResponse(boolean ok, String message, AccountDTO account) {
    }


}
