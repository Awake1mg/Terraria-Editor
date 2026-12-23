package com.terrariaeditor.core;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Small little-endian .NET BinaryReader/BinaryWriter compatible helpers. */
final class Bin {
    private Bin() {
    }

    static final class Reader {
        private final byte[] data;
        private int pos;

        Reader(byte[] data) {
            this.data = data;
        }

        int position() {
            return pos;
        }

        int remaining() {
            return data.length - pos;
        }

        byte[] take(int n) throws PlrFormatException {
            if (n < 0 || pos + n > data.length) {
                throw new PlrFormatException("存档数据在偏移 " + pos + " 处提前结束。");
            }
            byte[] out = new byte[n];
            System.arraycopy(data, pos, out, 0, n);
            pos += n;
            return out;
        }

        int u8() throws PlrFormatException {
            if (pos >= data.length) {
                throw new PlrFormatException("存档数据在偏移 " + pos + " 处提前结束。");
            }
            return data[pos++] & 0xff;
        }

        boolean bool(String field) throws PlrFormatException {
            int value = u8();
            if (value != 0 && value != 1) {
                throw new PlrFormatException(field + " 的布尔值无效（偏移 " + (pos - 1) + "）。");
            }
            return value == 1;
        }

        int i16() throws PlrFormatException {
            return (short) i32(2);
        }

        int u16() throws PlrFormatException {
            return i32(2) & 0xffff;
        }

        int i32() throws PlrFormatException {
            return i32(4);
        }

        private int i32(int bytes) throws PlrFormatException {
            if (pos + bytes > data.length) {
                throw new PlrFormatException("存档数据在偏移 " + pos + " 处提前结束。");
            }
            int value = 0;
            for (int i = 0; i < bytes; i++) {
                value |= (data[pos + i] & 0xff) << (8 * i);
            }
            pos += bytes;
            return value;
        }

        long u32() throws PlrFormatException {
            return Integer.toUnsignedLong(i32());
        }

        long i64() throws PlrFormatException {
            if (pos + 8 > data.length) {
                throw new PlrFormatException("存档数据在偏移 " + pos + " 处提前结束。");
            }
            long value = 0;
            for (int i = 0; i < 8; i++) {
                value |= (long) (data[pos + i] & 0xff) << (8 * i);
            }
            pos += 8;
            return value;
        }

        String string(String field) throws PlrFormatException {
            long length = 0;
            int shift = 0;
            for (int i = 0; i < 5; i++) {
                int b = u8();
                length |= (long) (b & 0x7f) << shift;
                if ((b & 0x80) == 0) {
                    break;
                }
                shift += 7;
                if (i == 4) {
                    throw new PlrFormatException(field + " 的长度前缀无效。");
                }
            }
            if (length < 0 || length > 1_048_576 || length > remaining()) {
                throw new PlrFormatException(field + " 长度异常（" + length + " 字节）。");
            }
            byte[] bytes = take((int) length);
            CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            try {
                return decoder.decode(ByteBuffer.wrap(bytes)).toString();
            } catch (CharacterCodingException e) {
                throw new PlrFormatException(field + " 不是有效的 UTF-8 文本。", e);
            }
        }
    }

    static final class Writer {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream(4096);

        void u8(int v) {
            out.write(v & 0xff);
        }

        void bool(boolean v) {
            u8(v ? 1 : 0);
        }

        void i16(int v) {
            out.write(v & 0xff);
            out.write((v >>> 8) & 0xff);
        }

        void i32(int v) {
            out.write(v & 0xff);
            out.write((v >>> 8) & 0xff);
            out.write((v >>> 16) & 0xff);
            out.write((v >>> 24) & 0xff);
        }

        void u32(long v) {
            i32((int) v);
        }

        void i64(long v) {
            for (int i = 0; i < 8; i++) {
                out.write((int) (v >>> (8 * i)) & 0xff);
            }
        }

        void string(String value) {
            byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
            int n = bytes.length;
            do {
                int b = n & 0x7f;
                n >>>= 7;
                if (n != 0) {
                    b |= 0x80;
                }
                out.write(b);
            } while (n != 0);
            out.write(bytes, 0, bytes.length);
        }

        void bytes(byte[] value) {
            out.write(value, 0, value.length);
        }

        byte[] toByteArray() {
            return out.toByteArray();
        }
    }
}
