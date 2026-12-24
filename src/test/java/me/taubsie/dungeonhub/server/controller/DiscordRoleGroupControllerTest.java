package me.taubsie.dungeonhub.server.controller;

import me.taubsie.dungeonhub.server.entities.DiscordRole;
import me.taubsie.dungeonhub.server.entities.DiscordRoleGroup;
import net.dungeonhub.enums.RoleAction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordRoleGroupControllerTest {

    private static DiscordRole role(long id) {
        return new DiscordRole(id, null, RoleAction.None, null);
    }

    private static DiscordRoleGroup group(long discordRoleId, long roleGroupId) {
        return new DiscordRoleGroup(role(discordRoleId), role(roleGroupId));
    }

    @Test
    void duplicateIsDetected() {
        List<DiscordRoleGroup> existing = List.of(group(1, 2));

        assertTrue(DiscordRoleGroupController.isDuplicate(existing, 1, 2));
        assertFalse(DiscordRoleGroupController.isDuplicate(existing, 2, 1));
        assertFalse(DiscordRoleGroupController.isDuplicate(existing, 1, 3));
        assertFalse(DiscordRoleGroupController.isDuplicate(List.of(), 1, 2));
    }

    @Test
    void directCircularReferenceIsDetected() {
        List<DiscordRoleGroup> existing = List.of(group(2, 1));

        assertTrue(DiscordRoleGroupController.createsCycle(existing, 1, 2));
    }

    @Test
    void transitiveCycleIsDetected() {
        List<DiscordRoleGroup> existing = List.of(
                group(2, 3),
                group(3, 4)
        );

        assertTrue(DiscordRoleGroupController.createsCycle(existing, 4, 2));
        assertTrue(DiscordRoleGroupController.createsCycle(existing, 3, 2));
    }

    @Test
    void selfReachableThroughCycleIsDetected() {
        List<DiscordRoleGroup> existing = List.of(
                group(1, 2),
                group(2, 3),
                group(3, 2)
        );

        assertTrue(DiscordRoleGroupController.createsCycle(existing, 2, 1));
    }

    @Test
    void acyclicGroupsAreAllowed() {
        List<DiscordRoleGroup> existing = List.of(
                group(1, 2),
                group(2, 3)
        );

        assertFalse(DiscordRoleGroupController.createsCycle(existing, 3, 4));
        assertFalse(DiscordRoleGroupController.createsCycle(existing, 1, 3));
        assertFalse(DiscordRoleGroupController.createsCycle(List.of(), 1, 2));
    }
}
