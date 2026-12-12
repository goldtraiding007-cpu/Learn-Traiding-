CREATE TABLE video_playback_positions (
                                          id UUID PRIMARY KEY,

                                          user_id UUID NOT NULL,
                                          video_id UUID NOT NULL,

                                          position_seconds NUMERIC(10, 3) NOT NULL,
                                          updated_at TIMESTAMPTZ NOT NULL,

                                          version BIGINT NOT NULL DEFAULT 0,

                                          CONSTRAINT fk_video_playback_positions_user
                                              FOREIGN KEY (user_id)
                                                  REFERENCES users(id),

                                          CONSTRAINT fk_video_playback_positions_video
                                              FOREIGN KEY (video_id)
                                                  REFERENCES module_videos(id)
                                                  ON DELETE CASCADE,

                                          CONSTRAINT uq_video_playback_positions_user_video
                                              UNIQUE (user_id, video_id),

                                          CONSTRAINT ck_video_playback_positions_seconds
                                              CHECK (
                                                  position_seconds >= 0
                                                      AND position_seconds <= 604800
                                                  ),

                                          CONSTRAINT ck_video_playback_positions_version
                                              CHECK (version >= 0)
);

CREATE INDEX ix_video_playback_positions_video
    ON video_playback_positions(video_id);