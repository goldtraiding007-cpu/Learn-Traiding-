ALTER TABLE module_videos
    ADD COLUMN duration_seconds NUMERIC(10, 3);

ALTER TABLE module_videos
    ADD CONSTRAINT ck_module_videos_duration
        CHECK (
            duration_seconds IS NULL
                OR (
                duration_seconds > 0
                    AND duration_seconds <= 604800
                )
            );

CREATE TABLE video_progress
(
    id                   UUID PRIMARY KEY,
    user_id              UUID           NOT NULL,
    video_id             UUID           NOT NULL,
    max_position_seconds NUMERIC(10, 3)  NOT NULL DEFAULT 0,
    started_at           TIMESTAMPTZ    NOT NULL,
    last_watched_at      TIMESTAMPTZ    NOT NULL,
    completed_at         TIMESTAMPTZ,

    CONSTRAINT fk_video_progress_user
        FOREIGN KEY (user_id)
            REFERENCES users (id),

    CONSTRAINT fk_video_progress_video
        FOREIGN KEY (video_id)
            REFERENCES module_videos (id)
            ON DELETE CASCADE,

    CONSTRAINT uk_video_progress_user_video
        UNIQUE (user_id, video_id),

    CONSTRAINT ck_video_progress_position
        CHECK (
            max_position_seconds >= 0
                AND max_position_seconds <= 604800
            )
);

CREATE INDEX idx_video_progress_video
    ON video_progress (video_id);