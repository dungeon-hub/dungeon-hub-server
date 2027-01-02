package me.taubsie.dungeonhub.server.repositories;

import me.taubsie.dungeonhub.server.entities.DiscordServer;
import me.taubsie.dungeonhub.server.entities.DiscordUser;
import me.taubsie.dungeonhub.server.entities.SkillEvent;
import me.taubsie.dungeonhub.server.entities.SkillEventParticipant;
import net.dungeonhub.enums.SkillEventResultStatus;
import net.dungeonhub.enums.SkillEventStatus;
import net.dungeonhub.enums.SkillEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the H2 migrations and checks the skill event mapping and queries against the resulting schema.
 */
@DataJpaTest(properties = {
        "spring.config.location=optional:classpath:/no-application-properties/",
        "spring.flyway.locations=classpath:migrations/h2",
        "spring.flyway.default-schema=flyway",
        "spring.jpa.hibernate.ddl-auto=none"
})
class SkillEventRepositoryTest {
    private static final Instant START = Instant.parse("2025-06-01T18:00:00Z");
    private static final Instant END = Instant.parse("2025-06-04T18:00:00Z");

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @EntityScan("me.taubsie.dungeonhub.server.entities")
    static class Config {
    }

    @Autowired
    private SkillEventRepository skillEventRepository;

    @Autowired
    private SkillEventParticipantRepository participantRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private DiscordServer server;
    private DiscordUser firstUser;
    private DiscordUser secondUser;
    private SkillEvent event;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("insert into \"dungeon-hub\".server (id) values (1)");
        jdbcTemplate.update("insert into \"dungeon-hub\".discord_user (id) values (1)");
        jdbcTemplate.update("insert into \"dungeon-hub\".discord_user (id) values (2)");

        server = entityManager.find(DiscordServer.class, 1L);
        firstUser = entityManager.find(DiscordUser.class, 1L);
        secondUser = entityManager.find(DiscordUser.class, 2L);

        event = skillEventRepository.save(new SkillEvent(server, "Farming Competition", SkillEventType.FarmingSkill, START, END, 1L, 100L));
        entityManager.flush();
        entityManager.clear();

        server = entityManager.find(DiscordServer.class, 1L);
        firstUser = entityManager.find(DiscordUser.class, 1L);
        secondUser = entityManager.find(DiscordUser.class, 2L);
        event = skillEventRepository.findById(event.getId()).orElseThrow();
    }

    @Test
    void eventIsStoredWithScheduledStatus() {
        var persisted = skillEventRepository.findById(event.getId()).orElseThrow();

        assertEquals("Farming Competition", persisted.getName());
        assertEquals(SkillEventType.FarmingSkill, persisted.getSkill());
        assertEquals(SkillEventStatus.Scheduled, persisted.getStatus());
        assertEquals(START, persisted.getStartAt());
        assertEquals(END, persisted.getEndAt());
        assertEquals(1L, persisted.getCreatedBy());
        assertEquals(100L, persisted.getChannelId());
    }

    @Test
    void eventsCanBeQueriedByServerAndStatus() {
        assertEquals(1, skillEventRepository.findAllByDiscordServer(server).size());
        assertEquals(1, skillEventRepository.findAllByDiscordServerAndStatus(server, SkillEventStatus.Scheduled).size());
        assertEquals(0, skillEventRepository.findAllByDiscordServerAndStatus(server, SkillEventStatus.Active).size());
        assertTrue(skillEventRepository.findByIdAndDiscordServer(event.getId(), server).isPresent());
    }

    @Test
    void participantsCanBeJoinedAndQueried() {
        participantRepository.save(new SkillEventParticipant(event, firstUser, UUID.randomUUID()));
        participantRepository.save(new SkillEventParticipant(event, secondUser, UUID.randomUUID()));
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, participantRepository.findAllByEvent(event).size());
        assertTrue(participantRepository.existsByEventAndUser(event, firstUser));
        assertTrue(participantRepository.findByEventAndUser(event, secondUser).isPresent());
        assertEquals(SkillEventResultStatus.Pending,
                participantRepository.findByEventAndUser(event, firstUser).orElseThrow().getResultStatus());
    }

    @Test
    void duplicateParticipantIsRejected() {
        participantRepository.save(new SkillEventParticipant(event, firstUser, UUID.randomUUID()));
        entityManager.flush();

        var duplicate = new SkillEventParticipant(event, firstUser, UUID.randomUUID());
        assertThrows(DataIntegrityViolationException.class, () -> participantRepository.saveAndFlush(duplicate));
    }

    @Test
    void leavingEventRemovesParticipant() {
        participantRepository.save(new SkillEventParticipant(event, firstUser, UUID.randomUUID()));
        participantRepository.save(new SkillEventParticipant(event, secondUser, UUID.randomUUID()));
        entityManager.flush();
        entityManager.clear();

        participantRepository.deleteByEventAndUser(event, firstUser);
        entityManager.flush();
        entityManager.clear();

        assertFalse(participantRepository.existsByEventAndUser(event, firstUser));
        assertEquals(1, participantRepository.findAllByEvent(event).size());
    }
}
