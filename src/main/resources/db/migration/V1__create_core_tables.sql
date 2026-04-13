-- ============================================================================
-- V1__create_core_tables.sql
-- WeCom Chat Content Archiving Application - Core Tables
-- Created for Flyway migration
-- ============================================================================

-- ----------------------------------------------------------------------------
-- Table: wecom_messages
-- Purpose: Store all WeCom message data (decrypted content)
-- Supports 30+ message types with flexible JSONB content schema
-- ----------------------------------------------------------------------------

CREATE TABLE wecom_messages (
    -- Primary key
    id              BIGSERIAL PRIMARY KEY,

    -- WeCom message identification
    msgid           VARCHAR(128) NOT NULL UNIQUE,  -- WeCom message ID (e.g., "CAQQ2fbb4QUY0On2rYSAgAMgip/yzgs=")
    msgtype         VARCHAR(32) NOT NULL,          -- text, image, voice, video, file, link, emotion, mixed, etc.
    action          VARCHAR(16) NOT NULL DEFAULT 'send',  -- send, recall, switch

    -- User and room identification
    from_user       VARCHAR(256) NOT NULL,         -- sender userid or external_userid
    to_list         JSONB NOT NULL DEFAULT '[]',   -- array of receiver IDs (1:1 or group)
    roomid          VARCHAR(128),                  -- group chat room ID, NULL for 1:1 conversations

    -- Message timing and sequencing
    msgtime         BIGINT NOT NULL,               -- UTC timestamp in milliseconds from WeCom
    seq             BIGINT NOT NULL,               -- WeCom sequence number for pagination

    -- Decrypted message content (structure varies by msgtype)
    content         JSONB NOT NULL,                 -- full decrypted message content

    -- Original encrypted data (for audit/reference, not used in normal operations)
    encrypt_random_key  TEXT,                      -- original encrypted key
    encrypt_chat_msg    TEXT,                      -- original encrypted message
    publickey_ver       INTEGER,                   -- RSA public key version for key rotation

    -- Timestamps
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- Table: sync_checkpoint
-- Purpose: Track WeCom API sync progress for reliable incremental syncing
-- Enables resumable syncs after failures
-- ----------------------------------------------------------------------------

CREATE TABLE sync_checkpoint (
    -- Primary key
    id              SERIAL PRIMARY KEY,

    -- Sync identification
    name            VARCHAR(128) NOT NULL UNIQUE,  -- e.g., 'wecom_message_sync'

    -- Sync progress tracking
    last_seq        BIGINT NOT NULL DEFAULT 0,     -- last processed WeCom seq number
    last_sync_time  TIMESTAMP WITH TIME ZONE,      -- when last sync completed successfully

    -- Sync status
    status          VARCHAR(32) NOT NULL DEFAULT 'IDLE',  -- IDLE, RUNNING, FAILED
    error_message   TEXT,                          -- last error details if FAILED
    records_processed INTEGER DEFAULT 0,          -- count of records processed in last sync

    -- Timestamps
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- Table: media_files
-- Purpose: Track media file downloads from WeCom SDK
-- Supports images, voice, video, and file message types
-- ----------------------------------------------------------------------------

CREATE TABLE media_files (
    -- Primary key
    id              BIGSERIAL PRIMARY KEY,

    -- Message reference
    msgid           VARCHAR(128) NOT NULL,         -- reference to wecom_messages.msgid

    -- WeCom SDK file identification
    sdkfileid       VARCHAR(512) NOT NULL UNIQUE,  -- WeCom SDK file ID for download

    -- File metadata
    filename        VARCHAR(512),                  -- original filename from WeCom
    filesize        BIGINT,                        -- file size in bytes
    content_type    VARCHAR(128),                  -- MIME type (image/jpeg, audio/amr, etc.)
    md5_hash        VARCHAR(64),                   -- MD5 checksum provided by WeCom

    -- Storage information (S3)
    storage_path    VARCHAR(1024),                 -- S3 object key
    storage_bucket  VARCHAR(256),                  -- S3 bucket name

    -- Download tracking
    download_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',  -- PENDING, DOWNLOADING, COMPLETED, FAILED
    download_attempts INTEGER NOT NULL DEFAULT 0, -- number of download attempts
    error_message   TEXT,                          -- last error if FAILED

    -- Timestamps
    downloaded_at   TIMESTAMP WITH TIME ZONE,      -- when download completed
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- Initial Data: Sync checkpoint for message sync
-- ----------------------------------------------------------------------------

INSERT INTO sync_checkpoint (name, last_seq, status)
VALUES ('wecom_message_sync', 0, 'IDLE');
