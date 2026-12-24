package me.taubsie.dungeonhub.server.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.dungeonhub.enums.SkillEventResultReason;
import net.dungeonhub.enums.SkillEventResultStatus;
import net.dungeonhub.model.skill_event.SkillEventParticipantModel;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Getter
@Entity(name = "skill_event_participant")
@Table(name = "skill_event_participant", schema = "dungeon-hub",
        uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "user_id"}))
@AllArgsConstructor
@NoArgsConstructor
public class SkillEventParticipant implements net.dungeonhub.structure.entity.Entity<SkillEventParticipantModel> {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "event_id", nullable = false)
    private SkillEvent event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "user_id", nullable = false)
    private DiscordUser user;

    @Column(name = "uuid", nullable = false)
    private UUID uuid;

    @Setter
    @Nullable
    @Column(name = "preferred_profile_id", length = 36)
    private UUID preferredProfileId;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Setter
    @Nullable
    @Column(name = "starting_xp")
    private Double startingXp;

    @Setter
    @Nullable
    @Column(name = "starting_snapshot_at")
    private Instant startingSnapshotAt;

    @Setter
    @Nullable
    @Column(name = "starting_profile_id", length = 36)
    private UUID startingProfileId;

    @Setter
    @Nullable
    @Column(name = "ending_xp")
    private Double endingXp;

    @Setter
    @Nullable
    @Column(name = "ending_snapshot_at")
    private Instant endingSnapshotAt;

    @Setter
    @Nullable
    @Column(name = "gained_xp")
    private Double gainedXp;

    @Setter
    @Enumerated
    @Column(name = "result_status", nullable = false)
    private SkillEventResultStatus resultStatus;

    @Setter
    @Nullable
    @Enumerated
    @Column(name = "result_reason")
    private SkillEventResultReason resultReason;

    public SkillEventParticipant(SkillEvent event, DiscordUser user, UUID uuid, @Nullable UUID preferredProfileId) {
        this.event = event;
        this.user = user;
        this.uuid = uuid;
        this.preferredProfileId = preferredProfileId;
        this.joinedAt = Instant.now();
        this.resultStatus = SkillEventResultStatus.PENDING;
    }

    @Override
    public @NotNull SkillEventParticipantModel toModel() {
        return new SkillEventParticipantModel(id, event.toModel(), user.toModel(), uuid, preferredProfileId, joinedAt,
                startingXp, startingSnapshotAt, startingProfileId, endingXp, endingSnapshotAt, gainedXp, resultStatus,
                resultReason);
    }
}
