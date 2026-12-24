package me.taubsie.dungeonhub.server.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.dungeonhub.enums.SkillEventStatus;
import net.dungeonhub.model.skill_event.SkillEventModel;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

@Getter
@Entity(name = "skill_event")
@Table(name = "skill_event", schema = "dungeon-hub")
@AllArgsConstructor
@NoArgsConstructor
public class SkillEvent implements net.dungeonhub.structure.entity.Entity<SkillEventModel> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "server_id", nullable = false)
    private DiscordServer discordServer;

    @Setter
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Setter
    @Column(name = "skill", nullable = false, length = 50)
    private String skill;

    @Setter
    @Enumerated
    @Column(name = "status", nullable = false)
    private SkillEventStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Setter
    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Setter
    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Setter
    @Column(name = "channel_id", nullable = false)
    private long channelId;

    @Setter
    @Nullable
    @Column(name = "discord_message_id")
    private Long discordMessageId;

    @Setter
    @Nullable
    @Column(name = "discord_event_id")
    private Long discordEventId;

    public SkillEvent(DiscordServer discordServer, String name, String skill, Instant startAt, Instant endAt,
                      long createdBy, long channelId) {
        this.discordServer = discordServer;
        this.name = name;
        this.skill = skill;
        this.status = SkillEventStatus.SCHEDULED;
        this.createdAt = Instant.now();
        this.startAt = startAt;
        this.endAt = endAt;
        this.createdBy = createdBy;
        this.channelId = channelId;
    }

    @Override
    public @NotNull SkillEventModel toModel() {
        return new SkillEventModel(id, discordServer.toModel(), name, skill, status, createdAt, startAt, endAt,
                createdBy, channelId, discordMessageId, discordEventId);
    }
}
