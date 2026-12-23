package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.season.SeasonVaultHandler;
import dev.minechase.core.api.season.model.SeasonVault;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/season-vaults")
public class InternalSeasonVaultController extends InternalSeasonController<SeasonVault> {

    public InternalSeasonVaultController() {
        super("season vault");
    }

    @Override
    protected SeasonVaultHandler handler() {
        return InternalApi.core().getSeasonVaultHandler();
    }

}
