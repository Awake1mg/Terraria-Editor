package com.terrariaeditor.core;

import java.nio.charset.StandardCharsets;

/** Serializer matching {@link PlayerParser}; field order follows player version 329. */
public final class PlayerSerializer {
    private static final byte[] MAGIC = "relogic".getBytes(StandardCharsets.US_ASCII);

    private PlayerSerializer() {
    }

    public static byte[] serialize(PlayerSave p) throws PlrFormatException {
        if (!PlayerSave.isSupportedVersion(p.version)) {
            throw new PlrFormatException("只能写出受支持的玩家版本 329（PC）或 326（移动版）。");
        }
        Bin.Writer w = new Bin.Writer();
        w.i32(p.version);
        w.bytes(MAGIC);
        w.u8(3);
        w.u32(p.fileRevision);
        w.i64(p.metadataFlags);

        w.string(p.name);
        w.u8(p.difficulty);
        w.i64(p.playTimeTicks);
        w.i32(p.hairStyle);
        w.u8(p.hairDye);
        w.u8(p.team);
        int hide1 = 0;
        int hide2 = 0;
        for (int i = 0; i < 8; i++) {
            if (p.hideVisibleAccessory[i]) {
                hide1 |= 1 << i;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (p.hideVisibleAccessory[8 + i]) {
                hide2 |= 1 << i;
            }
        }
        w.u8(hide1);
        w.u8(hide2);
        w.u8(p.hideMisc);
        w.u8(p.skinVariant);

        w.i32(p.statLife);
        w.i32(p.statLifeMax);
        w.i32(p.statMana);
        w.i32(p.statManaMax);
        w.bool(p.extraAccessory);
        w.bool(p.unlockedBiomeTorches);
        w.bool(p.usingBiomeTorches);
        w.bool(p.ateArtisanBread);
        w.bool(p.reservedFlag);
        w.bool(p.usedAegisCrystal);
        w.bool(p.usedAegisFruit);
        w.bool(p.usedArcaneCrystal);
        w.bool(p.usedGalaxyPearl);
        w.bool(p.usedGummyWorm);
        w.bool(p.usedAmbrosia);
        w.bool(p.downedDD2EventAnyDifficulty);
        w.i32(p.taxMoney);
        w.i32(p.deathsPve);
        w.i32(p.deathsPvp);

        for (PlayerSave.Color color : p.colors) {
            w.u8(color.r);
            w.u8(color.g);
            w.u8(color.b);
        }

        for (PlayerSave.Item item : p.armor) {
            writeEquipment(w, item, true);
        }
        for (PlayerSave.Item item : p.dye) {
            writeEquipment(w, item, true);
        }
        for (PlayerSave.Item item : p.inventory) {
            writeStackItem(w, item, true);
        }
        for (int i = 0; i < p.miscEquips.length; i++) {
            writeEquipment(w, p.miscEquips[i], false);
            writeEquipment(w, p.miscDyes[i], false);
        }
        for (PlayerSave.Item item : p.bank1) {
            writeStackItem(w, item, false);
        }
        for (PlayerSave.Item item : p.bank2) {
            writeStackItem(w, item, false);
        }
        for (PlayerSave.Item item : p.bank3) {
            writeStackItem(w, item, false);
        }
        for (PlayerSave.Item item : p.bank4) {
            writeStackItem(w, item, true);
        }
        w.u8(p.voidVaultInfo);

        for (PlayerSave.Buff buff : p.buffs) {
            w.i32(buff.id);
            w.i32(buff.timeTicks);
        }
        for (PlayerSave.SpawnPoint point : p.spawnPoints) {
            w.i32(point.x);
            w.i32(point.y);
            w.i32(point.worldId);
            w.string(point.worldName);
        }
        w.i32(-1);

        w.bool(p.hotbarLocked);
        for (boolean hidden : p.hideInfo) {
            w.bool(hidden);
        }
        w.i32(p.anglerQuestsFinished);
        for (int value : p.dpadRadialBindings) {
            w.i32(value);
        }
        for (int value : p.builderAccStatus) {
            w.i32(value);
        }
        w.i32(p.bartenderQuestLog);
        w.bool(p.dead);
        if (p.dead) {
            w.i32(p.respawnTimer);
        }
        w.i64(p.lastSaveTime);
        w.i32(p.golferScoreAccumulated);

        w.bool(p.creativeHeaderFlag);
        w.i32(p.creativeSacrifices.size());
        for (PlayerSave.CreativeSacrifice sacrifice : p.creativeSacrifices) {
            w.string(sacrifice.key);
            w.i32(sacrifice.value);
        }

        int tempMask = p.temporaryItemMask & ~0x0f;
        for (int bit = 0; bit < 4; bit++) {
            if (p.temporaryItems[bit] != null) {
                tempMask |= 1 << bit;
            }
        }
        w.u8(tempMask);
        for (int bit = 0; bit < 4; bit++) {
            if ((tempMask & (1 << bit)) != 0) {
                if (p.temporaryItems[bit] == null) {
                    throw new PlrFormatException("临时物品槽标记与内容不一致。");
                }
                writeStackItem(w, p.temporaryItems[bit], false);
            }
        }

        for (PlayerSave.PowerEntry entry : p.journeyPowers) {
            w.bool(true);
            w.i16(entry.id);
            if (entry.isFloatPower()) {
                w.i32(entry.rawBits);
            } else if (entry.id == 0 || entry.id == 5 || entry.id == 9
                    || entry.id == 10 || entry.id == 11 || entry.id == 13) {
                w.bool(entry.booleanValue());
            } else {
                throw new PlrFormatException("无法写出未知的旅途能力 ID " + entry.id + "。");
            }
        }
        w.bool(false);
        w.u8(p.superCartBits);
        w.i32(p.currentLoadoutIndex);
        for (PlayerSave.Loadout loadout : p.loadouts) {
            for (PlayerSave.Item item : loadout.armor) {
                writeStackItem(w, item, true);
            }
            for (PlayerSave.Item item : loadout.dye) {
                writeStackItem(w, item, true);
            }
            for (boolean hide : loadout.hide) {
                w.bool(hide);
            }
        }
        w.u8(p.voiceVariant);
        w.i32(p.voicePitchBits);
        w.i32(p.craftingRefundItems.size());
        for (PlayerSave.Item item : p.craftingRefundItems) {
            writeStackItem(w, item, false);
        }
        w.i32(p.oneTimeDialoguesSeen.size());
        for (String dialogue : p.oneTimeDialoguesSeen) {
            w.string(dialogue);
        }
        if (p.trailer != null && p.trailer.length > 0) {
            w.bytes(p.trailer);
        }
        return w.toByteArray();
    }

    private static void writeEquipment(Bin.Writer w, PlayerSave.Item item, boolean withFavorite) {
        w.i32(item.id);
        w.u8(item.prefix);
        if (withFavorite) {
            w.bool(item.favorite);
        }
    }

    private static void writeStackItem(Bin.Writer w, PlayerSave.Item item, boolean withFavorite) {
        w.i32(item.id);
        w.i32(item.stack);
        w.u8(item.prefix);
        if (withFavorite) {
            w.bool(item.favorite);
        }
    }
}
