package me.taubsie.dungeonhub.server.service;

import lombok.AllArgsConstructor;
import me.taubsie.dungeonhub.server.entities.DiscordServer;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import me.taubsie.dungeonhub.server.model.SkillEventInitializeModel;
import me.taubsie.dungeonhub.server.repositories.SkillEventRepository;
import net.dungeonhub.exceptions.EntityUnknownException;
import net.dungeonhub.model.skill_event.SkillEventCreationModel;
import net.dungeonhub.model.skill_event.SkillEventModel;
import net.dungeonhub.model.skill_event.SkillEventUpdateModel;
import net.dungeonhub.structure.entity.EntityService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Service
@AllArgsConstructor
public class SkillEventService implements EntityService<SkillEvent, SkillEventModel, SkillEventCreationModel,
        SkillEventInitializeModel, SkillEventUpdateModel> {

    private final SkillEventRepository skillEventRepository;

    @Override
    public @NotNull Optional<SkillEvent> loadEntityById(long id) {
        return skillEventRepository.findById(id);
    }

    public Optional<SkillEvent> loadEntityById(DiscordServer discordServer, long id) {
        return skillEventRepository.findByIdAndDiscordServer(id, discordServer);
    }

    @Override
    public @NotNull List<SkillEvent> findAllEntities() {
        return skillEventRepository.findAll();
    }

    public List<SkillEvent> findAllByServer(DiscordServer discordServer) {
        return skillEventRepository.findAllByDiscordServer(discordServer);
    }

    @Override
    public @NotNull SkillEvent createEntity(SkillEventInitializeModel initializationModel) {
        return saveEntity(initializationModel.toEntity());
    }

    @Override
    public boolean delete(long id) {
        return skillEventRepository.findById(id).map(entity -> {
            skillEventRepository.delete(entity);
            return true;
        }).orElse(false);
    }

    @Override
    public @NotNull SkillEvent saveEntity(@NotNull SkillEvent entity) {
        return skillEventRepository.save(entity);
    }

    @Override
    public Function<SkillEventModel, SkillEvent> toEntity() {
        return skillEventModel -> skillEventRepository.findById(skillEventModel.getId())
                .orElseThrow(() -> new EntityUnknownException(skillEventModel.getId()));
    }

    @Override
    public @NotNull Function<SkillEvent, SkillEventModel> toModel() {
        return SkillEvent::toModel;
    }

    @Override
    public @NotNull SkillEvent updateEntity(@NotNull SkillEvent skillEvent, @NotNull SkillEventUpdateModel updateModel) {
        if (updateModel.getName() != null) {
            skillEvent.setName(updateModel.getName());
        }

        if (updateModel.getSkill() != null) {
            skillEvent.setSkill(updateModel.getSkill());
        }

        if (updateModel.getStartAt() != null || updateModel.getDurationMinutes() != null) {
            Instant startAt = updateModel.getStartAt() != null ? updateModel.getStartAt() : skillEvent.getStartAt();
            long durationMinutes = updateModel.getDurationMinutes() != null ? updateModel.getDurationMinutes()
                    : Duration.between(skillEvent.getStartAt(), skillEvent.getEndAt()).toMinutes();

            skillEvent.setStartAt(startAt);
            skillEvent.setEndAt(startAt.plusSeconds(durationMinutes * 60));
        }

        if (updateModel.getChannelId() != null) {
            skillEvent.setChannelId(updateModel.getChannelId());
        }

        if (updateModel.getStatus() != null) {
            skillEvent.setStatus(updateModel.getStatus());
        }

        if (updateModel.getDiscordEventId() != null) {
            skillEvent.setDiscordEventId(updateModel.getDiscordEventId());
        }

        return skillEvent;
    }
}
