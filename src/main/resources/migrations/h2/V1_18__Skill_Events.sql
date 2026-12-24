set schema "dungeon-hub";

create table skill_event
(
    id                BIGINT AUTO_INCREMENT NOT NULL PRIMARY KEY,
    server_id         BIGINT                NOT NULL REFERENCES server (id),
    name              VARCHAR(100)          NOT NULL,
    skill             VARCHAR(50)           NOT NULL,
    status            INT                   NOT NULL,
    created_at        TIMESTAMP             NOT NULL,
    start_at          TIMESTAMP             NOT NULL,
    end_at            TIMESTAMP             NOT NULL,
    created_by        BIGINT                NOT NULL,
    channel_id        BIGINT                NOT NULL,
    discord_message_id BIGINT,
    discord_event_id  BIGINT
);

create table skill_event_participant
(
    id                  BIGINT AUTO_INCREMENT NOT NULL PRIMARY KEY,
    event_id            BIGINT                NOT NULL REFERENCES skill_event (id),
    user_id             BIGINT                NOT NULL REFERENCES discord_user (id),
    uuid                UUID                  NOT NULL,
    preferred_profile_id UUID,
    joined_at           TIMESTAMP             NOT NULL,
    starting_xp         DOUBLE,
    starting_snapshot_at TIMESTAMP,
    starting_profile_id UUID,
    ending_xp           DOUBLE,
    ending_snapshot_at  TIMESTAMP,
    gained_xp           DOUBLE,
    result_status       INT                   NOT NULL,
    result_reason       INT,
    CONSTRAINT uk_skill_event_participant UNIQUE (event_id, user_id)
);
