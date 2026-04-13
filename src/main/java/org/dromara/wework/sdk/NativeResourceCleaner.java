package org.dromara.wework.sdk;

import com.tencent.wework.Finance;

/**
 * Utility for managing native resource lifecycle (Slice and MediaData pointers).
 * <p>
 * Provides AutoCloseable wrappers so callers can use try-with-resources
 * and guarantee that native memory is always freed, even on exceptions.
 *
 * <pre>{@code
 * try (NativeResourceCleaner.Slice slice = NativeResourceCleaner.slice()) {
 *     Finance.GetChatData(sdk, seq, limit, proxy, passwd, timeout, slice.pointer());
 *     String content = slice.content();
 * }
 * }</pre>
 */
public final class NativeResourceCleaner {

    private NativeResourceCleaner() {
    }

    public static Slice slice() {
        return new Slice();
    }

    public static MediaDataWrapper mediaData() {
        return new MediaDataWrapper();
    }

    public static final class Slice implements AutoCloseable {
        private final long ptr;
        private boolean freed;

        private Slice() {
            this.ptr = Finance.NewSlice();
        }

        public long pointer() {
            return ptr;
        }

        public String content() {
            return Finance.GetContentFromSlice(ptr);
        }

        public int length() {
            return Finance.GetSliceLen(ptr);
        }

        @Override
        public void close() {
            if (!freed) {
                Finance.FreeSlice(ptr);
                freed = true;
            }
        }
    }

    public static final class MediaDataWrapper implements AutoCloseable {
        private final long ptr;
        private boolean freed;

        private MediaDataWrapper() {
            this.ptr = Finance.NewMediaData();
        }

        public long pointer() {
            return ptr;
        }

        public String outIndexBuf() {
            return Finance.GetOutIndexBuf(ptr);
        }

        public byte[] data() {
            return Finance.GetData(ptr);
        }

        public int dataLen() {
            return Finance.GetDataLen(ptr);
        }

        public int indexLen() {
            return Finance.GetIndexLen(ptr);
        }

        public boolean isFinished() {
            return Finance.IsMediaDataFinish(ptr) == 1;
        }

        @Override
        public void close() {
            if (!freed) {
                Finance.FreeMediaData(ptr);
                freed = true;
            }
        }
    }
}