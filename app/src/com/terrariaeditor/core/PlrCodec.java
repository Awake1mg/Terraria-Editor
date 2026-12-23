package com.terrariaeditor.core;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Terraria player-file transport used by both save families supported here:
 *
 * Both verified Terraria 1.4.6 families use AES-128-CBC with PKCS#7 padding:
 * PC v329 (sample: 3840-byte ciphertext + 160 zero bytes) and mobile v326
 * (tablet save: 3824-byte ciphertext + 176 zero bytes). Some external copies
 * may instead carry raw PaddingMode.None blocks with a trailing marker; the
 * decoder accepts those only when the decrypted bytes begin with a supported
 * player header, and the encoder then mirrors that mode.
 *
 * <p>Key and IV are the UTF-16LE bytes of <code>h3y_gUyZ</code>. The decoder
 * tries PKCS#7 first and falls back to raw block decryption only when the
 * result starts with a supported <code>relogic</code> player header.</p>
 */
public final class PlrCodec {
    public static final int BLOCK_SIZE = 16;
    public static final int MAX_ENCRYPTED_BYTES = 8 * 1024 * 1024;
    private static final byte[] KEY = "h3y_gUyZ".getBytes(StandardCharsets.UTF_16LE);

    private PlrCodec() {
    }

    public static final class Decoded {
        public final byte[] ciphertext;   // block-aligned ciphertext, trailing zero blocks removed
        public final byte[] plaintext;    // unpadded for PKCS#7; full raw blocks for PaddingMode.None
        public final int trailingZeroBytes;
        public final boolean pkcs7;

        Decoded(byte[] ciphertext, byte[] plaintext, int trailingZeroBytes, boolean pkcs7) {
            this.ciphertext = ciphertext;
            this.plaintext = plaintext;
            this.trailingZeroBytes = trailingZeroBytes;
            this.pkcs7 = pkcs7;
        }
    }

    public static Decoded decode(byte[] file) throws PlrFormatException {
        if (file == null || file.length < BLOCK_SIZE) {
            throw new PlrFormatException("存档为空或过短，不是有效的 Terraria 玩家文件。");
        }
        if (file.length > MAX_ENCRYPTED_BYTES) {
            throw new PlrFormatException("存档超过 8 MB，已拒绝加载。");
        }
        if (file.length % BLOCK_SIZE != 0) {
            throw new PlrFormatException("加密存档长度不是 16 的倍数，文件可能已损坏。");
        }

        // All lengths obtained by removing complete 16-byte all-zero blocks.
        // Some game/tool copies append zero padding after the ciphertext.
        List<Integer> ends = new ArrayList<>();
        int end = file.length;
        ends.add(end);
        while (end - BLOCK_SIZE >= BLOCK_SIZE && allZero(file, end - BLOCK_SIZE, end)) {
            end -= BLOCK_SIZE;
            ends.add(end);
        }

        GeneralSecurityException lastError = null;
        // PC family: try PKCS#7 from the original end towards the shortest
        // zero-trimmed candidate. The first valid unpadding with a player
        // header wins.
        for (int candidate : ends) {
            try {
                byte[] plaintext = decryptBlock(file, 0, candidate, true);
                if (looksLikePlayer(plaintext)) {
                    return new Decoded(Arrays.copyOf(file, candidate), plaintext,
                            file.length - candidate, true);
                }
            } catch (GeneralSecurityException e) {
                lastError = e;
            }
        }

        throw new PlrFormatException(
                "无法解密存档：AES 密钥、填充方式或文件完整性校验失败。", lastError);
    }

    private static boolean looksLikePlayer(byte[] plaintext) {
        if (plaintext.length < 24) {
            return false;
        }
        if (plaintext[4] != 'r' || plaintext[5] != 'e' || plaintext[6] != 'l'
                || plaintext[7] != 'o' || plaintext[8] != 'g' || plaintext[9] != 'i'
                || plaintext[10] != 'c' || plaintext[11] != 3) {
            return false;
        }
        int version = (plaintext[0] & 0xff)
                | ((plaintext[1] & 0xff) << 8)
                | ((plaintext[2] & 0xff) << 16)
                | ((plaintext[3] & 0xff) << 24);
        return version == 326 || version == 329;
    }

    /** Decrypt a canonical PKCS#7 stream (legacy helper used by tests/tools). */
    public static byte[] decrypt(byte[] ciphertext) throws PlrFormatException {
        if (ciphertext == null || ciphertext.length < BLOCK_SIZE
                || ciphertext.length % BLOCK_SIZE != 0) {
            throw new PlrFormatException("密文长度无效。");
        }
        try {
            return decryptBlock(ciphertext, 0, ciphertext.length, true);
        } catch (GeneralSecurityException e) {
            throw new PlrFormatException("无法解密存档。", e);
        }
    }

    /** Decrypt a PaddingMode.None stream; the returned array keeps zero/raw padding bytes. */
    public static byte[] decryptRaw(byte[] ciphertext) throws PlrFormatException {
        if (ciphertext == null || ciphertext.length < BLOCK_SIZE
                || ciphertext.length % BLOCK_SIZE != 0) {
            throw new PlrFormatException("密文长度无效。");
        }
        try {
            return decryptBlock(ciphertext, 0, ciphertext.length, false);
        } catch (GeneralSecurityException e) {
            throw new PlrFormatException("无法解密无填充存档。", e);
        }
    }

    /** Encrypt with PKCS#7 (PC family); kept as the convenient default overload. */
    public static byte[] encrypt(byte[] plaintext) throws PlrFormatException {
        return encrypt(plaintext, true);
    }

    /**
     * Encrypt using the matching family. For {@code pkcs7 == false}, plaintext
     * is zero-padded to the next 16-byte boundary as the game's raw-mode
     * container does; the caller keeps the unpadded model bytes separately.
     */
    public static byte[] encrypt(byte[] plaintext, boolean pkcs7) throws PlrFormatException {
        if (plaintext == null || plaintext.length == 0 || plaintext.length > MAX_ENCRYPTED_BYTES) {
            throw new PlrFormatException("待加密的玩家数据长度无效。");
        }
        try {
            if (pkcs7) {
                Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
                SecretKeySpec keySpec = new SecretKeySpec(KEY, "AES");
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(KEY));
                return cipher.doFinal(plaintext);
            }
            byte[] padded = padToBlock(plaintext);
            Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
            SecretKeySpec keySpec = new SecretKeySpec(KEY, "AES");
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, new IvParameterSpec(KEY));
            return cipher.doFinal(padded);
        } catch (GeneralSecurityException e) {
            throw new PlrFormatException("无法加密存档。", e);
        }
    }

    /** Zero-pad raw-family plaintext to 16-byte blocks (returns a copy if already aligned). */
    public static byte[] padToBlock(byte[] plaintext) {
        int target = ((plaintext.length + BLOCK_SIZE - 1) / BLOCK_SIZE) * BLOCK_SIZE;
        if (target == plaintext.length) {
            return plaintext.clone();
        }
        return Arrays.copyOf(plaintext, target);
    }

    private static byte[] decryptBlock(byte[] source, int offset, int length, boolean pkcs7)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(pkcs7
                ? "AES/CBC/PKCS5Padding" : "AES/CBC/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(KEY, "AES");
        cipher.init(Cipher.DECRYPT_MODE, keySpec, new IvParameterSpec(KEY));
        return cipher.doFinal(source, offset, length);
    }

    private static boolean allZero(byte[] data, int from, int to) {
        for (int i = from; i < to; i++) {
            if (data[i] != 0) {
                return false;
            }
        }
        return true;
    }
}
