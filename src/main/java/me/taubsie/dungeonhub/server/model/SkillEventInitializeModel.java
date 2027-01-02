package me.taubsie.dungeonhub.server.model;

import lombok.AllArgsConstructor;
import me.taubsie.dungeonhub.server.entities.DiscordServer;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import net.dungeonhub.enums.SkillEventType;
import net.dungeonhub.model.skill_event.SkillEventCreationModel;
import net.dungeonhub.model.skill_event.SkillEventModel;
import net.dungeonhub.structure.model.InitializeModel;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

@AllArgsConstructor
public class SkillEventInitializeModel implements InitializeModel<SkillEvent, SkillEventModel, SkillEventCreationModel> {
    private final DiscordServer discordServer;
    private String name;
    private SkillEventType skill;
    private Instant startAt;
    private Instant endAt;
    private long createdBy;
    private long channelId;

    public SkillEventInitializeModel(DiscordServer discordServer, long createdBy) {
        this.discordServer = discordServer;
        this.createdBy = createdBy;
    }

    @Override
    public @NotNull SkillEvent toEntity() {
        return new SkillEvent(discordServer, name, skill, startAt, endAt, createdBy, channelId);
    }

    @Override
    public @NotNull SkillEventInitializeModel fromCreationModel(SkillEventCreationModel creationModel) {
        this.name = creationModel.getName();
        this.skill = creationModel.getSkill();
        this.startAt = creationModel.getStartAt();
        this.endAt = creationModel.getStartAt().plusSeconds(creationModel.getDurationMinutes() * 60);
        this.channelId = creationModel.getChannelId();

        return this;
    }
}
