package com.terrariaeditor.core;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * A loaded player plus the information needed for safe local editing.
 *
 * <p>On open we verify two things before exposing the save: the parsed model
 * re-serialises to exactly the decrypted bytes, and re-encrypting those bytes
 * reproduces the encrypted stream. Both supported Terraria 1.4.6 families
 * (PC v329 and mobile v326) use PKCS#7; the codec additionally mirrors a raw
 * PaddingMode.None container if such a file validates. Editing never touches
 * the file on disk until the host Android activity writes returned bytes.</p>
 */
public final class EditorSession {
    private String fileName;
    private byte[] savedPlaintext;
    private byte[] canonicalFile; // block-aligned ciphertext without the container's trailing zeros
    private PlayerSave player;
    private boolean dirty;
    private final int trailingZeroBytes;
    private final boolean pkcs7;

    private EditorSession(String fileName, PlayerSave player, byte[] plaintext,
                          byte[] ciphertext, int trailingZeroBytes, boolean pkcs7) {
        this.fileName = fileName;
        this.player = player;
        this.savedPlaintext = plaintext;
        this.canonicalFile = ciphertext;
        this.trailingZeroBytes = trailingZeroBytes;
        this.pkcs7 = pkcs7;
    }

    public static EditorSession load(byte[] encryptedFile, String fileName) throws PlrFormatException {
        PlrCodec.Decoded decoded = PlrCodec.decode(encryptedFile);
        PlayerSave player = PlayerParser.parse(decoded.plaintext);
        byte[] check = PlayerSerializer.serialize(player);
        if (!MessageDigest.isEqual(check, decoded.plaintext)) {
            throw new PlrFormatException("解析保真校验失败：该存档包含尚未识别的字段，已停止载入以保护原档。");
        }
        byte[] reencrypted = PlrCodec.encrypt(decoded.plaintext, decoded.pkcs7);
        if (!MessageDigest.isEqual(reencrypted, decoded.ciphertext)) {
            throw new PlrFormatException("加密往返校验失败：重新加密的密文与存档不一致，已停止载入。");
        }
        return new EditorSession(fileName, player, decoded.plaintext, decoded.ciphertext,
                decoded.trailingZeroBytes, decoded.pkcs7);
    }

    public PlayerSave getPlayer() {
        return player;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName == null || fileName.trim().isEmpty() ? "player.plr" : fileName;
    }

    public boolean isDirty() {
        return dirty;
    }

    public boolean isPkcs7() {
        return pkcs7;
    }

    /** "PKCS7" for both verified 1.4.6 families, "NONE" for raw fallback files. */
    public String getPaddingMode() {
        return pkcs7 ? "PKCS7" : "NONE";
    }

    public int getTrailingZeroBytes() {
        return trailingZeroBytes;
    }

    public int getOutputTrailingZeroBytes() {
        // Mobile raw-mode files are written as ciphertext + the container's
        // original zero tail. PC v329 output stays a compact PKCS#7 stream.
        return pkcs7 ? 0 : trailingZeroBytes;
    }

    public long getSavedPlaintextBytes() {
        return savedPlaintext.length;
    }

    public long getOutputBytes() {
        return canonicalFile.length + getOutputTrailingZeroBytes();
    }

    public void markDirty() {
        dirty = true;
    }

    private byte[] encryptForMode(byte[] plain) throws PlrFormatException {
        return PlrCodec.encrypt(plain, pkcs7);
    }

    private byte[] withContainerTail(byte[] ciphertext) {
        int tail = getOutputTrailingZeroBytes();
        if (tail <= 0) {
            return ciphertext;
        }
        byte[] result = Arrays.copyOf(ciphertext, ciphertext.length + tail);
        // Arrays.copyOf zero-fills the appended tail.
        return result;
    }

    /** Bytes that a "Save as" now would write; revision is incremented only for dirty edits. */
    public byte[] previewEncrypted() throws PlrFormatException {
        if (!dirty) {
            return withContainerTail(canonicalFile.clone());
        }
        long oldRevision = player.fileRevision;
        try {
            player.fileRevision = (oldRevision + 1L) & 0xffffffffL;
            byte[] plain = PlayerSerializer.serialize(player);
            byte[] encrypted = encryptForMode(plain);
            // Never offer bytes that cannot be decrypted back to the exact model output.
            byte[] verify = pkcs7 ? PlrCodec.decrypt(encrypted) : PlrCodec.decryptRaw(encrypted);
            byte[] expected = pkcs7 ? plain : PlrCodec.padToBlock(plain);
            if (!MessageDigest.isEqual(expected, verify)) {
                throw new PlrFormatException("写出前的往返校验失败，未生成存档。");
            }
            return withContainerTail(encrypted);
        } finally {
            player.fileRevision = oldRevision;
        }
    }

    /** Call only after the host activity successfully wrote {@link #previewEncrypted()}. */
    public void markSaved() throws PlrFormatException {
        if (dirty) {
            player.fileRevision = (player.fileRevision + 1L) & 0xffffffffL;
            dirty = false;
        }
        savedPlaintext = PlayerSerializer.serialize(player);
        canonicalFile = encryptForMode(savedPlaintext);
    }

    /** Discard unsaved edits and return to the last loaded or saved state. */
    public void resetUnsaved() throws PlrFormatException {
        player = PlayerParser.parse(savedPlaintext);
        dirty = false;
        canonicalFile = encryptForMode(savedPlaintext);
    }

    public byte[] previewPlaintext() throws PlrFormatException {
        return PlayerSerializer.serialize(player);
    }

    public byte[] currentEncrypted() throws PlrFormatException {
        return previewEncrypted();
    }

    public static String sha256Hex(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >>> 4) & 0xf, 16));
                sb.append(Character.forDigit(b & 0xf, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
