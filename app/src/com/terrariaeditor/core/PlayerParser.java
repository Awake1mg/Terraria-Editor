package com.terrariaeditor.core;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Parser for the complete player record in Terraria 1.4.6 (file version 329). */
public final class PlayerParser {
    private static final byte[] MAGIC = "relogic".getBytes(StandardCharsets.US_ASCII);
    public static final int MAX_SPAWN_POINTS = 200;
    public static final int MAX_SACRIFICES = 20_000;
    public static final int MAX_TEMPORARY_REFS = 20_000;

    private PlayerParser() {
    }

    public static PlayerSave parse(byte[] plaintext) throws PlrFormatException {
        if (plaintext == null) {
            throw new PlrFormatException("玩家数据为空。");
        }
        Bin.Reader r = new Bin.Reader(plaintext);
        PlayerSave p = new PlayerSave();
        p.version = r.i32();
        if (!PlayerSave.isSupportedVersion(p.version)) {
            throw new PlrFormatException("暂仅支持 Terraria 1.4.6 的玩家版本 329（PC）或 326（移动版），此存档版本为 "
                    + p.version + "。");
        }
        byte[] magic = r.take(7);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new PlrFormatException("文件头不是 relogic，可能不是 Terraria 玩家存档。");
        }
        int fileType = r.u8();
        if (fileType != 3) {
            throw new PlrFormatException("文件类型为 " + fileType + "，不是玩家存档（3）。");
        }
        p.fileRevision = r.u32();
        p.metadataFlags = r.i64();

        p.name = r.string("玩家名");
        p.difficulty = r.u8();
        p.playTimeTicks = r.i64();
        p.hairStyle = r.i32();
        p.hairDye = r.u8();
        p.team = r.u8(); // v283+

        int hide1 = r.u8();
        int hide2 = r.u8();
        for (int i = 0; i < 8; i++) {
            p.hideVisibleAccessory[i] = ((hide1 >>> i) & 1) != 0;
        }
        for (int i = 0; i < 2; i++) {
            p.hideVisibleAccessory[8 + i] = ((hide2 >>> i) & 1) != 0;
        }
        p.hideMisc = r.u8();
        p.skinVariant = r.u8();

        p.statLife = r.i32();
        p.statLifeMax = r.i32();
        p.statMana = r.i32();
        p.statManaMax = r.i32();
        p.extraAccessory = r.bool("额外饰品栏");
        p.unlockedBiomeTorches = r.bool("生物群落火把解锁");
        p.usingBiomeTorches = r.bool("生物群落火把启用");
        p.ateArtisanBread = r.bool("工匠面包");
        p.reservedFlag = r.bool("保留标记"); // v324+
        p.usedAegisCrystal = r.bool("埃癸斯水晶");
        p.usedAegisFruit = r.bool("埃癸斯果");
        p.usedArcaneCrystal = r.bool("奥术水晶");
        p.usedGalaxyPearl = r.bool("银河珍珠");
        p.usedGummyWorm = r.bool("黏滑虫饵");
        p.usedAmbrosia = r.bool("仙馔密酒");
        p.downedDD2EventAnyDifficulty = r.bool("撒旦军队事件");
        p.taxMoney = r.i32();
        p.deathsPve = r.i32();
        p.deathsPvp = r.i32();

        for (int i = 0; i < p.colors.length; i++) {
            p.colors[i] = new PlayerSave.Color(r.u8(), r.u8(), r.u8());
        }

        for (int i = 0; i < p.armor.length; i++) {
            p.armor[i] = readEquipment(r, true); // v322+ favorited flag
        }
        for (int i = 0; i < p.dye.length; i++) {
            p.dye[i] = readEquipment(r, true);
        }
        for (int i = 0; i < p.inventory.length; i++) {
            p.inventory[i] = readStackItem(r, true);
        }
        for (int i = 0; i < p.miscEquips.length; i++) {
            p.miscEquips[i] = readEquipment(r, false);
            p.miscDyes[i] = readEquipment(r, false);
        }

        for (int i = 0; i < p.bank1.length; i++) {
            p.bank1[i] = readStackItem(r, false);
        }
        for (int i = 0; i < p.bank2.length; i++) {
            p.bank2[i] = readStackItem(r, false);
        }
        for (int i = 0; i < p.bank3.length; i++) {
            p.bank3[i] = readStackItem(r, false);
        }
        for (int i = 0; i < p.bank4.length; i++) {
            p.bank4[i] = readStackItem(r, true);
        }
        p.voidVaultInfo = r.u8();

        for (PlayerSave.Buff buff : p.buffs) {
            buff.id = r.i32();
            buff.timeTicks = r.i32();
        }

        for (int i = 0; i < MAX_SPAWN_POINTS; i++) {
            int x = r.i32();
            if (x == -1) {
                break;
            }
            PlayerSave.SpawnPoint point = new PlayerSave.SpawnPoint();
            point.x = x;
            point.y = r.i32();
            point.worldId = r.i32();
            point.worldName = r.string("出生点世界名");
            p.spawnPoints.add(point);
            if (i == MAX_SPAWN_POINTS - 1) {
                throw new PlrFormatException("出生点列表超过 200 项或缺少结束标记。");
            }
        }

        p.hotbarLocked = r.bool("快捷栏锁定");
        for (int i = 0; i < p.hideInfo.length; i++) {
            p.hideInfo[i] = r.bool("信息面板隐藏");
        }
        p.anglerQuestsFinished = r.i32();
        for (int i = 0; i < p.dpadRadialBindings.length; i++) {
            p.dpadRadialBindings[i] = r.i32();
        }
        for (int i = 0; i < p.builderAccStatus.length; i++) {
            p.builderAccStatus[i] = r.i32();
        }
        p.bartenderQuestLog = r.i32();
        p.dead = r.bool("死亡状态");
        if (p.dead) {
            p.respawnTimer = r.i32();
        }
        p.lastSaveTime = r.i64();
        p.golferScoreAccumulated = r.i32();

        p.creativeHeaderFlag = r.bool("旅途献祭头标记"); // v282+
        int sacrificeCount = r.i32();
        if (sacrificeCount < 0 || sacrificeCount > MAX_SACRIFICES) {
            throw new PlrFormatException("旅途献祭条目数异常（" + sacrificeCount + "）。");
        }
        for (int i = 0; i < sacrificeCount; i++) {
            PlayerSave.CreativeSacrifice sacrifice = new PlayerSave.CreativeSacrifice();
            sacrifice.key = r.string("献祭条目名");
            sacrifice.value = r.i32();
            p.creativeSacrifices.add(sacrifice);
        }

        p.temporaryItemMask = r.u8();
        for (int bit = 0; bit < 4; bit++) {
            if ((p.temporaryItemMask & (1 << bit)) != 0) {
                p.temporaryItems[bit] = readStackItem(r, false);
            }
        }

        while (r.bool("旅途能力起始标记")) {
            int powerId = r.i16();
            int rawBits;
            if (isFloatPower(powerId)) {
                rawBits = r.i32();
            } else if (isBooleanPower(powerId)) {
                rawBits = r.bool("旅途能力开关") ? 1 : 0;
            } else {
                throw new PlrFormatException("遇到尚未支持的旅途能力 ID " + powerId
                        + "，为避免破坏数据已停止解析。");
            }
            p.journeyPowers.add(new PlayerSave.PowerEntry(powerId, rawBits));
        }

        p.superCartBits = r.u8();
        p.currentLoadoutIndex = r.i32();
        for (PlayerSave.Loadout loadout : p.loadouts) {
            for (int i = 0; i < loadout.armor.length; i++) {
                loadout.armor[i] = readStackItem(r, true);
            }
            for (int i = 0; i < loadout.dye.length; i++) {
                loadout.dye[i] = readStackItem(r, true);
            }
            for (int i = 0; i < loadout.hide.length; i++) {
                loadout.hide[i] = r.bool("装备预设隐藏标记");
            }
        }

        p.voiceVariant = r.u8();
        p.voicePitchBits = r.i32();

        int refundCount = r.i32();
        if (refundCount < 0 || refundCount > MAX_TEMPORARY_REFS) {
            throw new PlrFormatException("合成返还条目数异常（" + refundCount + "）。");
        }
        for (int i = 0; i < refundCount; i++) {
            p.craftingRefundItems.add(readStackItem(r, false));
        }

        int dialogueCount = r.i32();
        if (dialogueCount < 0 || dialogueCount > MAX_TEMPORARY_REFS) {
            throw new PlrFormatException("一次性对话条目数异常（" + dialogueCount + "）。");
        }
        for (int i = 0; i < dialogueCount; i++) {
            p.oneTimeDialoguesSeen.add(r.string("一次性对话"));
        }

        if (r.remaining() > 0) {
            p.trailer = r.take(r.remaining());
        }
        return p;
    }

    private static PlayerSave.Item readEquipment(Bin.Reader r, boolean withFavorite)
            throws PlrFormatException {
        int id = r.i32();
        int prefix = r.u8();
        boolean favorite = withFavorite && r.bool("装备收藏标记");
        PlayerSave.Item item = new PlayerSave.Item(id, id != 0 ? 1 : 0, prefix, favorite, false);
        return item;
    }

    private static PlayerSave.Item readStackItem(Bin.Reader r, boolean withFavorite)
            throws PlrFormatException {
        int id = r.i32();
        int stack = r.i32();
        int prefix = r.u8();
        boolean favorite = withFavorite && r.bool("物品收藏标记");
        return new PlayerSave.Item(id, stack, prefix, favorite, true);
    }

    private static boolean isFloatPower(int id) {
        return id == 8 || id == 12 || id == 14;
    }

    private static boolean isBooleanPower(int id) {
        return id == 0 || id == 5 || id == 9 || id == 10 || id == 11 || id == 13;
    }
}
