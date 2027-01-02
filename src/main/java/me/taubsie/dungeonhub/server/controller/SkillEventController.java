package me.taubsie.dungeonhub.server.controller;

import me.taubsie.dungeonhub.server.entities.DiscordServer;
import me.taubsie.dungeonhub.server.entities.DiscordUser;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import me.taubsie.dungeonhub.server.entities.SkillEventParticipant;
import me.taubsie.dungeonhub.server.model.SkillEventInitializeModel;
import me.taubsie.dungeonhub.server.service.*;
import net.dungeonhub.enums.SkillEventStatus;
import net.dungeonhub.model.skill_event.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/server/{server}/skill-event")
@PreAuthorize("hasAuthority('server_' + @requestHelper.getPathVariable('server')) || hasAnyRole('bot', 'admin')")
public class SkillEventController {
    private static final long MAX_DURATION_DAYS = 30;

    private final SkillEventService skillEventService;
    private final SkillEventParticipantService skillEventParticipantService;
    private final DiscordServerService discordServerService;
    private final DiscordUserService discordUserService;
    private final AuthenticationService authenticationService;

    @Autowired
    public SkillEventController(SkillEventService skillEventService,
                                SkillEventParticipantService skillEventParticipantService,
                                DiscordServerService discordServerService,
                                DiscordUserService discordUserService,
                                AuthenticationService authenticationService) {
        this.skillEventService = skillEventService;
        this.skillEventParticipantService = skillEventParticipantService;
        this.discordServerService = discordServerService;
        this.discordUserService = discordUserService;
        this.authenticationService = authenticationService;
    }

    @GetMapping("all")
    public List<SkillEventModel> getSkillEvents(@PathVariable("server") long serverId,
                                                @RequestParam(value = "status", required = false) SkillEventStatus status) {
        DiscordServer discordServer = discordServerService.getOrCreate(serverId);

        if (status != null) {
            return skillEventService.findAllByServer(discordServer).stream()
                    .filter(skillEvent -> skillEvent.getStatus() == status)
                    .map(SkillEvent::toModel)
                    .toList();
        }

        return skillEventService.findAllByServer(discordServer).stream()
                .map(SkillEvent::toModel)
                .toList();
    }

    @GetMapping("{id}")
    public SkillEventModel getSkillEvent(@PathVariable("server") long serverId, @PathVariable long id) {
        return loadSkillEvent(serverId, id).toModel();
    }

    @PostMapping
    public SkillEventModel createSkillEvent(@PathVariable("server") long serverId,
                                            @RequestBody SkillEventCreationModel creationModel,
                                            Authentication authentication) {
        if (creationModel.getName() == null || creationModel.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The event name must not be empty.");
        }

        if (creationModel.getName().length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The event name is too long.");
        }

        if (creationModel.getSkill() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The skill must not be empty.");
        }

        if (creationModel.getStartAt() == null || creationModel.getStartAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start time (" + creationModel.getStartAt() + ") must not be in the past.");
        }

        if (creationModel.getDurationMinutes() <= 0
                || creationModel.getDurationMinutes() > MAX_DURATION_DAYS * 24 * 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The duration is invalid.");
        }

        if (creationModel.getChannelId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The announcement channel is invalid.");
        }

        DiscordServer discordServer = discordServerService.getOrCreate(serverId);
        long createdBy = authenticationService.getLoggedInDiscordId(authentication).orElse(0L);

        return skillEventService.createEntity(
                new SkillEventInitializeModel(discordServer, createdBy).fromCreationModel(creationModel)
        ).toModel();
    }

    @PutMapping("{id}")
    public SkillEventModel updateSkillEvent(@PathVariable("server") long serverId, @PathVariable long id,
                                            @RequestBody SkillEventUpdateModel updateModel) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);

        if (updateModel.getDurationMinutes() != null
                && (updateModel.getDurationMinutes() <= 0
                || updateModel.getDurationMinutes() > MAX_DURATION_DAYS * 24 * 60)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The duration is invalid.");
        }

        if (updateModel.getName() != null && updateModel.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The event name must not be empty.");
        }

        if (updateModel.getName() != null && updateModel.getName().length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The event name is too long.");
        }

        if (updateModel.getChannelId() != null && updateModel.getChannelId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The announcement channel is invalid.");
        }

        return skillEventService.update(skillEvent, updateModel).toModel();
    }

    @GetMapping("{id}/participants")
    public List<SkillEventParticipantModel> getParticipants(@PathVariable("server") long serverId,
                                                            @PathVariable long id) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);

        return skillEventParticipantService.findAllByEvent(skillEvent).stream()
                .map(SkillEventParticipant::toModel)
                .toList();
    }

    @PostMapping("{id}/join")
    public SkillEventParticipantModel joinEvent(@PathVariable("server") long serverId, @PathVariable long id,
                                                @RequestBody(required = false) SkillEventJoinModel joinModel,
                                                Authentication authentication) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);

        if (skillEvent.getStatus() != SkillEventStatus.Scheduled
                || !skillEvent.getStartAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This event can't be joined anymore.");
        }

        DiscordUser user = resolveCallingUser(authentication, joinModel);

        if (user.getMinecraftId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Please link your ingame account before joining an event.");
        }

        if (skillEventParticipantService.isParticipant(skillEvent, user)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already joined this event.");
        }

        try {
            return skillEventParticipantService.join(skillEvent, user,
                    joinModel != null ? joinModel.getProfileId() : null).toModel();
        } catch (DataIntegrityViolationException exception) {
            // concurrent join requests can both pass the existence check; the unique constraint
            // then rejects one of them
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already joined this event.");
        }
    }

    @PostMapping("{id}/leave")
    public SkillEventParticipantModel leaveEvent(@PathVariable("server") long serverId, @PathVariable long id,
                                                 @RequestBody(required = false) SkillEventJoinModel joinModel,
                                                 Authentication authentication) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);

        if (skillEvent.getStatus() != SkillEventStatus.Scheduled
                || !skillEvent.getStartAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You can only leave an event before it starts.");
        }

        DiscordUser user = resolveCallingUser(authentication, joinModel);

        SkillEventParticipant participant = skillEventParticipantService.findByEventAndUser(skillEvent, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You haven't joined this event."));

        SkillEventParticipantModel model = participant.toModel();
        skillEventParticipantService.leave(skillEvent, user);

        return model;
    }

    @PutMapping("{id}/participants/{user}")
    public SkillEventParticipantModel updateParticipant(@PathVariable("server") long serverId, @PathVariable long id,
                                                        @PathVariable("user") long userId,
                                                        @RequestBody SkillEventParticipantUpdateModel updateModel) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);
        DiscordUser user = discordUserService.loadEntityById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        SkillEventParticipant participant = skillEventParticipantService.findByEventAndUser(skillEvent, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (updateModel.getSelectedProfileId() != null && participant.getSelectedProfileId() != null
                && !participant.getSelectedProfileId().equals(updateModel.getSelectedProfileId())
                && (skillEvent.getStatus() != SkillEventStatus.Scheduled
                || !skillEvent.getStartAt().isAfter(Instant.now()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The profile can only be changed before the event starts.");
        }

        return skillEventParticipantService.updateResult(participant, updateModel).toModel();
    }

    /**
     * Selects the SkyBlock profile of a participant. Only possible while the event is still
     * SCHEDULED; once the event starts, the profile is frozen for the rest of the event.
     * The bot calls this when a participant picks a profile in the management menu of the
     * event announcement.
     */
    @PutMapping("{id}/participants/{user}/profile")
    public SkillEventParticipantModel selectProfile(@PathVariable("server") long serverId, @PathVariable long id,
                                                    @PathVariable("user") long userId,
                                                    @RequestBody SkillEventProfileSelectModel selectModel) {
        SkillEvent skillEvent = loadSkillEvent(serverId, id);

        if (skillEvent.getStatus() != SkillEventStatus.Scheduled
                || !skillEvent.getStartAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The profile can only be changed before the event starts.");
        }

        if (selectModel.getProfileId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No profile selected.");
        }

        DiscordUser user = discordUserService.loadEntityById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        SkillEventParticipant participant = skillEventParticipantService.findByEventAndUser(skillEvent, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You haven't joined this event."));

        return skillEventParticipantService.selectProfile(participant, selectModel.getProfileId()).toModel();
    }

    private SkillEvent loadSkillEvent(long serverId, long id) {
        DiscordServer discordServer = discordServerService.getOrCreate(serverId);

        return skillEventService.loadEntityById(discordServer, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * Resolves the Discord user of a join/leave request. Dashboard users are identified by the
     * discord-id claim of their token. The bot sends the user id of the user that clicked a
     * button in the join model instead.
     */
    private DiscordUser resolveCallingUser(Authentication authentication, SkillEventJoinModel joinModel) {
        Optional<Long> discordId = authenticationService.getLoggedInDiscordId(authentication);

        Long userId;
        if (discordId.isPresent()) {
            userId = discordId.get();
        } else if (isBotOrAdmin(authentication) && joinModel != null && joinModel.getUserId() != null) {
            userId = joinModel.getUserId();
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Couldn't resolve the Discord user.");
        }

        return discordUserService.loadEntityById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private boolean isBotOrAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority.getAuthority().equals("ROLE_bot") || authority.getAuthority().equals("ROLE_admin")) {
                return true;
            }
        }

        return false;
    }
}
