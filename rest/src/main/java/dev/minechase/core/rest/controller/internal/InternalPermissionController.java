package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.api.ScopedPermission;
import dev.minechase.core.api.permission.PermissionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Permissions given to one player. Permissions of a rank are part of the rank.
 */
@RestController
@RequestMapping("/api/internal/permissions")
public class InternalPermissionController extends InternalPlayerDocumentController<ScopedPermission> {

    public InternalPermissionController() {
        super("permission");
    }

    @Override
    protected PermissionHandler handler() {
        return InternalApi.core().getPermissionHandler();
    }

}
