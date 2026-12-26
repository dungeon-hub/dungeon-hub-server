package me.taubsie.dungeonhub.server.service;

import lombok.AllArgsConstructor;
import me.taubsie.dungeonhub.server.entities.DiscordUser;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import me.taubsie.dungeonhub.server.entities.SkillEventParticipant;
import me.taubsie.dungeonhub.server.repositories.SkillEventParticipantRepository;
import net.dungeonhub.model.skill_event.SkillEventParticipantUpdateModel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class SkillEventParticipantService {

    private final SkillEventParticipantRepository skillEventParticipantRepository;

    public List<SkillEventParticipant> findAllByEvent(SkillEvent event) {
        return skillEventParticipantRepository.findAllByEvent(event);
    }

    public Optional<SkillEventParticipant> findByEventAndUser(SkillEvent event, DiscordUser user) {
        return skillEventParticipantRepository.findByEventAndUser(event, user);
    }

    public boolean isParticipant(SkillEvent event, DiscordUser user) {
        return skillEventParticipantRepository.existsByEventAndUser(event, user);
    }

    public @NotNull SkillEventParticipant join(SkillEvent event, DiscordUser user) {
        return skillEventParticipantRepository.save(
                new SkillEventParticipant(event, user, user.getMinecraftId())
        );
    }

    @Transactional
    public void leave(SkillEvent event, DiscordUser user) {
        skillEventParticipantRepository.deleteByEventAndUser(event, user);
    }

    public @NotNull SkillEventParticipant selectProfile(@NotNull SkillEventParticipant participant,
                                                        @NotNull java.util.UUID profileId) {
        participant.setSelectedProfileId(profileId);
        return skillEventParticipantRepository.save(participant);
    }

    public @NotNull SkillEventParticipant updateResult(@NotNull SkillEventParticipant participant,
                                                       @NotNull SkillEventParticipantUpdateModel updateModel) {
        if (updateModel.getSelectedProfileId() != null) {
            participant.setSelectedProfileId(updateModel.getSelectedProfileId());
        }

        if (updateModel.getStartingXp() != null) {
            participant.setStartingXp(updateModel.getStartingXp());
        }

        if (updateModel.getStartingSnapshotAt() != null) {
            participant.setStartingSnapshotAt(updateModel.getStartingSnapshotAt());
        }

        if (updateModel.getEndingXp() != null) {
            participant.setEndingXp(updateModel.getEndingXp());
        }

        if (updateModel.getEndingSnapshotAt() != null) {
            participant.setEndingSnapshotAt(updateModel.getEndingSnapshotAt());
        }

        if (updateModel.getGainedXp() != null) {
            participant.setGainedXp(updateModel.getGainedXp());
        }

        if (updateModel.getResultStatus() != null) {
            participant.setResultStatus(updateModel.getResultStatus());
        }

        if (updateModel.getResultReason() != null) {
            participant.setResultReason(updateModel.getResultReason());
        }

        return skillEventParticipantRepository.save(participant);
    }
}
