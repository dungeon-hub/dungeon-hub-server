package me.taubsie.dungeonhub.server.repositories;

import me.taubsie.dungeonhub.server.entities.DiscordUser;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import me.taubsie.dungeonhub.server.entities.SkillEventParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillEventParticipantRepository extends JpaRepository<SkillEventParticipant, Long> {
    List<SkillEventParticipant> findAllByEvent(SkillEvent event);

    Optional<SkillEventParticipant> findByEventAndUser(SkillEvent event, DiscordUser user);

    boolean existsByEventAndUser(SkillEvent event, DiscordUser user);

    void deleteByEventAndUser(SkillEvent event, DiscordUser user);
}
