-- V2: Add indexes for query performance

-- GIN index on wecom_messages.content (JSONB for containment queries)
CREATE INDEX idx_wecom_messages_content_gin ON wecom_messages USING GIN (content);

-- B-tree index on wecom_messages.seq (for pagination/ordering)
CREATE INDEX idx_wecom_messages_seq ON wecom_messages (seq);

-- B-tree index on wecom_messages.msgtime (for time-range queries)
CREATE INDEX idx_wecom_messages_msgtime ON wecom_messages (msgtime);

-- B-tree index on wecom_messages.from_user (for sender queries)
CREATE INDEX idx_wecom_messages_from_user ON wecom_messages (from_user);

-- B-tree index on wecom_messages.roomid (for room/chat queries)
CREATE INDEX idx_wecom_messages_roomid ON wecom_messages (roomid);

-- B-tree composite index on wecom_messages(msgtype, msgtime) (for type+time queries)
CREATE INDEX idx_wecom_messages_type_time ON wecom_messages (msgtype, msgtime);

-- B-tree index on media_files.download_status (for querying pending/failed downloads)
CREATE INDEX idx_media_files_download_status ON media_files (download_status);

-- B-tree composite index on media_files(download_status, download_attempts) (for retry queries)
CREATE INDEX idx_media_files_status_attempts ON media_files (download_status, download_attempts);

-- B-tree index on sync_checkpoint.status (for querying running/failed syncs)
CREATE INDEX idx_sync_checkpoint_status ON sync_checkpoint (status);
