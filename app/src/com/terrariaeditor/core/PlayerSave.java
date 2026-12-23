package com.terrariaeditor.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Lossless in-memory model of a Terraria 1.4.6 (player file version 329) save.
 *
 * <p>Field names follow the meaning used by the game and TEdit. Collections are
 * kept in their exact on-disk slot order, including empty slots and otherwise
 * unusual legacy values. The parser/serializer never silently normalises a file;
 * that is what allows a load/save cycle to be byte-for-byte identical.</p>
 */
public final class PlayerSave {
    public static final int SUPPORTED_VERSION = 329;

    public static boolean isSupportedVersion(int version) {
        return version == 326 || version == 329;
    }

    public int version = SUPPORTED_VERSION;
    public long fileRevision;          // uint32
    public long metadataFlags;         // uint64; bit 0 is "favorite"

    public String name = "";
    public int difficulty;             // 0 Classic, 1 Mediumcore, 2 Hardcore, 3 Journey
    public long playTimeTicks;         // .NET TimeSpan ticks (10,000,000 per second)
    public int hairStyle;
    public int hairDye;
    public int team;
    public final boolean[] hideVisibleAccessory = new boolean[10];
    public int hideMisc;
    public int skinVariant;

    public int statLife;
    public int statLifeMax;
    public int statMana;
    public int statManaMax;

    public boolean extraAccessory;
    public boolean unlockedBiomeTorches;
    public boolean usingBiomeTorches;
    public boolean ateArtisanBread;
    public boolean reservedFlag; // v324+ reserved boolean, normally false
    public boolean usedAegisCrystal;
    public boolean usedAegisFruit;
    public boolean usedArcaneCrystal;
    public boolean usedGalaxyPearl;
    public boolean usedGummyWorm;
    public boolean usedAmbrosia;
    public boolean downedDD2EventAnyDifficulty;
    public int taxMoney;
    public int deathsPve;
    public int deathsPvp;

    public final Color[] colors = new Color[7];
    public final Item[] armor = PlayerSave.items(20);
    public final Item[] dye = PlayerSave.items(10);
    public final Item[] inventory = PlayerSave.items(58);
    public final Item[] miscEquips = PlayerSave.items(5);
    public final Item[] miscDyes = PlayerSave.items(5);
    public final Item[] bank1 = PlayerSave.items(40);
    public final Item[] bank2 = PlayerSave.items(40);
    public final Item[] bank3 = PlayerSave.items(40);
    public final Item[] bank4 = PlayerSave.items(40);
    public int voidVaultInfo;

    public final Buff[] buffs = new Buff[44];
    public final List<SpawnPoint> spawnPoints = new ArrayList<>();
    public boolean hotbarLocked;
    public final boolean[] hideInfo = new boolean[13];
    public int anglerQuestsFinished;
    public final int[] dpadRadialBindings = new int[4];
    public final int[] builderAccStatus = new int[12];
    public int bartenderQuestLog;
    public boolean dead;
    public int respawnTimer;
    public long lastSaveTime;
    public int golferScoreAccumulated;

    public boolean creativeHeaderFlag;
    public final List<CreativeSacrifice> creativeSacrifices = new ArrayList<>();
    public int temporaryItemMask;
    public final Item[] temporaryItems = new Item[4]; // null == slot absent
    public final List<PowerEntry> journeyPowers = new ArrayList<>();
    public int superCartBits;
    public int currentLoadoutIndex;
    public final Loadout[] loadouts = new Loadout[] {new Loadout(), new Loadout(), new Loadout()};
    public int voiceVariant;
    public int voicePitchBits; // raw IEEE-754 bits, kept exactly
    public final List<Item> craftingRefundItems = new ArrayList<>();
    public final List<String> oneTimeDialoguesSeen = new ArrayList<>();
    public byte[] trailer = new byte[0];

    public PlayerSave() {
        for (int i = 0; i < colors.length; i++) {
            colors[i] = new Color(255, 255, 255);
        }
        for (int i = 0; i < buffs.length; i++) {
            buffs[i] = new Buff();
        }
        for (int i = 0; i < dpadRadialBindings.length; i++) {
            dpadRadialBindings[i] = -1;
        }
    }

    public static Item[] items(int count) {
        Item[] result = new Item[count];
        for (int i = 0; i < count; i++) {
            result[i] = new Item();
        }
        return result;
    }

    public boolean getFavorite() {
        return (metadataFlags & 1L) != 0;
    }

    public void statsSet(int life, int lifeMax, int mana, int manaMax) {
        statLife = life;
        statLifeMax = lifeMax;
        statMana = mana;
        statManaMax = manaMax;
    }

    public void setFavorite(boolean value) {
        metadataFlags = value ? (metadataFlags | 1L) : (metadataFlags & ~1L);
    }

    public boolean getSuperCartUnlocked() {
        return (superCartBits & 1) != 0;
    }

    public void setSuperCartUnlocked(boolean value) {
        superCartBits = value ? (superCartBits | 1) : (superCartBits & ~1);
    }

    public boolean getSuperCartEnabled() {
        return (superCartBits & 2) != 0;
    }

    public void setSuperCartEnabled(boolean value) {
        superCartBits = value ? (superCartBits | 2) : (superCartBits & ~2);
    }

    public PowerEntry findPower(int id) {
        for (PowerEntry entry : journeyPowers) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    public static final class Color {
        public int r;
        public int g;
        public int b;

        public Color(int r, int g, int b) {
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    public static final class Item {
        public int id;
        public int stack;
        public int prefix;
        public boolean favorite;
        public boolean hasStack;

        public Item() {
        }

        public Item(int id, int stack, int prefix, boolean favorite, boolean hasStack) {
            this.id = id;
            this.stack = stack;
            this.prefix = prefix;
            this.favorite = favorite;
            this.hasStack = hasStack;
        }

        public boolean isEmpty() {
            return id == 0;
        }
    }

    public static final class Buff {
        public int id;
        public int timeTicks;
    }

    public static final class SpawnPoint {
        public int x;
        public int y;
        public int worldId;
        public String worldName = "";
    }

    public static final class CreativeSacrifice {
        public String key;
        public int value;
    }

    public static final class PowerEntry {
        public int id;
        public int rawBits; // bool: 0/1; float: raw IEEE-754 bits

        public PowerEntry() {
        }

        public PowerEntry(int id, int rawBits) {
            this.id = id;
            this.rawBits = rawBits;
        }

        public boolean isFloatPower() {
            return id == 8 || id == 12 || id == 14;
        }

        public boolean booleanValue() {
            return rawBits != 0;
        }

        public void setBoolean(boolean value) {
            rawBits = value ? 1 : 0;
        }

        public float floatValue() {
            return Float.intBitsToFloat(rawBits);
        }

        public void setFloat(float value) {
            rawBits = Float.floatToIntBits(value);
        }
    }

    public static final class Loadout {
        public final Item[] armor = PlayerSave.items(20);
        public final Item[] dye = PlayerSave.items(10);
        public final boolean[] hide = new boolean[10];
    }
}
