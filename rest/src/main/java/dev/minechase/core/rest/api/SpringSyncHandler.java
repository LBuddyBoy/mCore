package dev.minechase.core.rest.api;

import dev.minechase.core.api.sync.WebsiteSyncHandler;
import dev.minechase.core.api.sync.model.WebsiteSyncInformation;
import dev.minechase.core.rest.model.Account;
import dev.minechase.core.rest.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * @author Ethan Toups (https://www.ethantoups.dev/)
 * @version 1.0
 * @since 8/19/2025
 */

@Component
@RequiredArgsConstructor
public class SpringSyncHandler extends WebsiteSyncHandler {

    private final AccountService accountService;

    @Override
    public void receiveUnlink(WebsiteSyncInformation link) {
        super.receiveUnlink(link);

        Account account;

        try {
            account = this.accountService.getAccountById(link.getWebsiteUserId());
        } catch (UsernameNotFoundException e) {
            return; // The account was deleted, so there is nothing to clear.
        }

        // It may be linked to another player by now.
        if (!link.getPlayerUUID().toString().equals(account.getMinecraftUUID())) return;

        account.setMinecraftUUID(null);
        this.accountService.saveAccount(account);
    }

}
