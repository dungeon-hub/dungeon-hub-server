package me.taubsie.dungeonhub.server.repositories;

import me.taubsie.dungeonhub.server.entities.DiscordServer;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import net.dungeonhub.enums.SkillEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillEventRepository extends JpaRepository<SkillEvent, Long> {
    Optional<SkillEvent> findByIdAndDiscordServer(long id, DiscordServer discordServer);

    List<SkillEvent> findAllByDiscordServer(DiscordServer discordServer);

    List<SkillEvent> findAllByDiscordServerAndStatus(DiscordServer discordServer, SkillEventStatus status);
}
