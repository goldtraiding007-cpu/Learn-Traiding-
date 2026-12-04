CREATE TABLE module_videos (
   id UUID PRIMARY KEY,

   module_id UUID NOT NULL,

   title VARCHAR(200) NOT NULL,
   video_url VARCHAR(2048) NOT NULL,
   associated_text TEXT NOT NULL DEFAULT '',

   position INTEGER NOT NULL,

   created_at TIMESTAMPTZ NOT NULL,
   updated_at TIMESTAMPTZ NOT NULL,

   CONSTRAINT fk_module_videos_module
       FOREIGN KEY (module_id)
           REFERENCES formation_modules(id),

   CONSTRAINT ck_module_videos_title
       CHECK (length(trim(title)) > 0),

   CONSTRAINT ck_module_videos_url
       CHECK (length(trim(video_url)) > 0),

   CONSTRAINT ck_module_videos_position
       CHECK (position >= 1),

   CONSTRAINT uq_module_videos_position
       UNIQUE (module_id, position)
           DEFERRABLE INITIALLY DEFERRED
);