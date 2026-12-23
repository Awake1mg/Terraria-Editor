package com.terrariaeditor.core;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Dependency-free test runner: java ... CoreRoundTrip path/to/Awake1mg.plr */
public final class CoreRoundTrip {
    private static int checks;

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2) {
            throw new IllegalArgumentException("usage: CoreRoundTrip <Awake1mg.plr> [mobile-326.plr]");
        }
        Path file = Path.of(args[0]);
        byte[] originalFile = Files.readAllBytes(file);
        EditorSession session = EditorSession.load(originalFile, "Awake1mg.plr");
        PlayerSave p = session.getPlayer();

        eq(329, p.version, "version");
        eq("你爸", p.name, "name");
        eq(0, p.difficulty, "difficulty");
        eq(4, p.team, "team");
        eq(80, p.hairStyle, "hair");
        eq(9, p.skinVariant, "skin variant");
        eq(463, p.statLife, "life");
        eq(500, p.statLifeMax, "life max");
        eq(200, p.statMana, "mana");
        eq(200, p.statManaMax, "mana max");
        eq(true, p.extraAccessory, "demon heart");
        eq(false, p.reservedFlag, "reserved bool");
        eq(true, p.ateArtisanBread, "artisan bread");
        eq(true, p.usedAmbrosia, "ambrosia");
        eq(true, p.downedDD2EventAnyDifficulty, "DD2");
        eq(2600, p.taxMoney, "tax money");
        eq(199, p.deathsPve, "deaths pve");
        eq(2, p.deathsPvp, "deaths pvp");
        eq(7, p.colors.length, "colors length");
        eq(237, p.colors[0].r, "hair color R");
        eq(206, p.colors[0].g, "hair color G");
        eq(8, p.colors[0].b, "hair color B");
        eq(2199, p.armor[0].id, "armor 0");
        eq(5000, p.armor[3].id, "armor 3");
        eq(65, p.armor[3].prefix, "armor 3 prefix");
        eq(1050, p.dye[0].id, "dye 0");
        eq(757, p.inventory[0].id, "inventory 0");
        eq(57, p.inventory[1].prefix, "inventory 1 prefix");
        eq(true, p.inventory[2].favorite, "inventory 2 favorite");
        eq(1179, p.inventory[54].id, "ammo 0");
        eq(9404, p.inventory[54].stack, "ammo 0 stack");
        eq(5131, p.miscEquips[0].id, "pet");
        eq(0, p.miscDyes[0].id, "pet dye");
        eq(74, p.bank1[0].id, "piggy bank coin");
        eq(12, p.bank1[0].stack, "piggy bank coin stack");
        eq(2354, p.bank1[4].id, "piggy bank item");
        eq(4987, p.bank1[4].stack, "piggy bank item stack");
        eq(3858, p.bank2[0].id, "safe item");
        eq(0, p.bank3[0].id, "forge empty");
        eq(289, p.bank4[0].id, "void bag item");
        eq(9950, p.bank4[0].stack, "void bag stack");
        eq(true, p.bank4[0].favorite, "void bag favorite");
        eq(1, p.voidVaultInfo, "void vault info");
        eq(76, p.buffs[0].id, "buff 0");
        eq(13420, p.buffs[0].timeTicks, "buff 0 ticks");
        eq(299, p.buffs[4].id, "buff 4");
        eq(21, p.buffs[5].id, "buff 5");
        eq(37, p.anglerQuestsFinished, "angler");
        eq(1, p.bartenderQuestLog, "bartender");
        eq(5251019016856874554L, p.lastSaveTime, "save time");
        eq(3, p.journeyPowers.size(), "power count");
        eq(5, p.journeyPowers.get(0).id, "power 0 id");
        eq(false, p.journeyPowers.get(0).booleanValue(), "godmode");
        eq(11, p.journeyPowers.get(1).id, "power 1 id");
        eq(true, p.journeyPowers.get(1).booleanValue(), "placement range");
        eq(14, p.journeyPowers.get(2).id, "power 2 id");
        near(0.5f, p.journeyPowers.get(2).floatValue(), "spawn rate");
        eq(3, p.superCartBits, "super cart bits");
        eq(0, p.currentLoadoutIndex, "current loadout");
        eq(2367, p.loadouts[0].armor[6].id, "loadout 0 armor");
        eq(1547, p.loadouts[1].armor[0].id, "loadout 1 armor");
        eq(3990, p.loadouts[1].armor[3].id, "loadout 1 accessory");
        eq(1792, p.loadouts[2].armor[10].id, "loadout 2 armor");
        eq(3, p.voiceVariant, "voice");
        near(0.8f, Float.intBitsToFloat(p.voicePitchBits), "pitch");
        eq(0, p.craftingRefundItems.size(), "refunds");
        eq(0, p.oneTimeDialoguesSeen.size(), "dialogues");
        eq(160, session.getTrailingZeroBytes(), "trailing zeros");
        eq(3840L, session.getOutputBytes(), "canonical encrypted length");
        eq(3827L, session.getSavedPlaintextBytes(), "plaintext length");

        byte[] preview = session.previewEncrypted();
        check(Arrays.equals(Arrays.copyOf(originalFile, 3840), preview),
                "unchanged export is byte-identical to the canonical encrypted prefix");
        eq(session.isDirty(), false, "fresh session is clean");
        eq(p.fileRevision, 0L, "revision stays zero before edit");

        // Edit many different areas, export, re-open the bytes, and verify persistence.
        p.name = "Terraria测试";
        p.difficulty = 3;
        p.team = 6;
        p.hairStyle = 7;
        p.hairDye = 2;
        p.statsSet(350, 500, 140, 200);
        p.extraAccessory = true;
        p.unlockedBiomeTorches = true;
        p.usingBiomeTorches = true;
        p.usedAegisFruit = true;
        p.colors[0] = new PlayerSave.Color(10, 20, 30);
        p.colors[6] = new PlayerSave.Color(240, 241, 242);
        p.armor[4] = new PlayerSave.Item(42, 1, 82, true, false);
        p.dye[1] = new PlayerSave.Item(1059, 1, 0, true, false);
        p.inventory[0] = new PlayerSave.Item(4956, 1, 82, true, true);
        p.inventory[12] = new PlayerSave.Item(2, 777, 0, true, true);
        p.bank1[0] = new PlayerSave.Item(74, 999, 0, false, true);
        p.bank4[39] = new PlayerSave.Item(42, 1, 0, true, true);
        p.buffs[1].id = 2;
        p.buffs[1].timeTicks = 3600;
        p.anglerQuestsFinished = 50;
        p.taxMoney = 4321;
        p.deathsPve = 7;
        PlayerSave.PowerEntry god = p.findPower(5);
        if (god == null) {
            god = new PlayerSave.PowerEntry(5, 0);
            p.journeyPowers.add(god);
        }
        god.setBoolean(true);
        PlayerSave.PowerEntry speed = p.findPower(8);
        if (speed == null) {
            speed = new PlayerSave.PowerEntry(8, Float.floatToIntBits(0.5f));
            p.journeyPowers.add(speed);
        }
        speed.setFloat(0.75f);
        p.setSuperCartEnabled(false);
        p.currentLoadoutIndex = 1;
        p.loadouts[0].armor[6].id = 2365;
        p.loadouts[1].dye[2] = new PlayerSave.Item(1059, 1, 0, false, true);
        p.loadouts[1].hide[3] = true;
        p.voiceVariant = 1;
        p.voicePitchBits = Float.floatToIntBits(-0.25f);
        session.markDirty();

        byte[] changed = session.previewEncrypted();
        check(changed.length % 16 == 0, "output is block aligned");
        check(!Arrays.equals(changed, preview), "edited export differs");
        eq(0L, p.fileRevision, "preview does not mutate revision");
        PlayerSave reopened = PlayerParser.parse(PlrCodec.decrypt(changed));
        eq(1L, reopened.fileRevision, "edited save increments revision");
        eq("Terraria测试", reopened.name, "edited name");
        eq(3, reopened.difficulty, "edited difficulty");
        eq(6, reopened.team, "edited team");
        eq(7, reopened.hairStyle, "edited hair");
        eq(2, reopened.hairDye, "edited hair dye");
        eq(350, reopened.statLife, "edited life");
        eq(140, reopened.statMana, "edited mana");
        eq(30, reopened.colors[0].b, "edited hair color");
        eq(242, reopened.colors[6].b, "edited shoe color");
        eq(42, reopened.armor[4].id, "edited armor");
        eq(true, reopened.armor[4].favorite, "edited armor favorite");
        eq(4956, reopened.inventory[0].id, "edited inventory");
        eq(82, reopened.inventory[0].prefix, "edited inventory prefix");
        eq(777, reopened.inventory[12].stack, "edited inventory stack");
        eq(999, reopened.bank1[0].stack, "edited piggy bank");
        eq(42, reopened.bank4[39].id, "edited void bag");
        eq(2, reopened.buffs[1].id, "edited buff");
        eq(3600, reopened.buffs[1].timeTicks, "edited buff ticks");
        eq(50, reopened.anglerQuestsFinished, "edited angler");
        eq(4321, reopened.taxMoney, "edited tax");
        eq(true, reopened.findPower(5).booleanValue(), "edited godmode");
        near(0.75f, reopened.findPower(8).floatValue(), "edited time speed");
        eq(false, reopened.getSuperCartEnabled(), "edited super cart");
        eq(1, reopened.currentLoadoutIndex, "edited loadout index");
        eq(2365, reopened.loadouts[0].armor[6].id, "edited loadout item");
        eq(1059, reopened.loadouts[1].dye[2].id, "edited loadout dye");
        eq(true, reopened.loadouts[1].hide[3], "edited loadout hide");
        eq(-0.25f, Float.intBitsToFloat(reopened.voicePitchBits), "edited pitch");
        // Exporting the already-edited model a second time would increment again;
        // after marking saved, the session baseline advances to the new file.
        session.markSaved();
        eq(1L, session.getPlayer().fileRevision, "markSaved commits revision once");
        eq(false, session.isDirty(), "markSaved clears dirty");
        check(Arrays.equals(changed, session.previewEncrypted()),
                "second preview after markSaved is stable");

        // Reset drops unsaved edits after a save.
        session.getPlayer().name = "discard me";
        session.markDirty();
        session.resetUnsaved();
        eq("Terraria测试", session.getPlayer().name, "reset after save");
        eq(false, session.isDirty(), "clean after reset");

        // Reset before any save restores the untouched original values.
        EditorSession fresh = EditorSession.load(originalFile, "Awake1mg.plr");
        fresh.getPlayer().name = "temp";
        fresh.markDirty();
        fresh.resetUnsaved();
        eq("你爸", fresh.getPlayer().name, "reset before save");
        eq(true, Arrays.equals(fresh.previewEncrypted(), preview), "original preserved after reset");

        // A fully populated synthetic player exercises every serialized area.
        PlayerSave synthetic = makeSynthetic();
        byte[] syntheticPlain = PlayerSerializer.serialize(synthetic);
        PlayerSave reparsed = PlayerParser.parse(syntheticPlain);
        check(Arrays.equals(syntheticPlain, PlayerSerializer.serialize(reparsed)),
                "synthetic save round-trips byte-for-byte");
        byte[] encrypted = PlrCodec.encrypt(syntheticPlain);
        EditorSession syntheticSession = EditorSession.load(encrypted, "synthetic.plr");
        eq("合成测试 ✓", syntheticSession.getPlayer().name, "synthetic name");
        eq(2, syntheticSession.getPlayer().spawnPoints.size(), "synthetic spawn points");
        eq(2, syntheticSession.getPlayer().creativeSacrifices.size(), "synthetic sacrifices");
        eq(5, syntheticSession.getPlayer().temporaryItemMask & 0xf, "synthetic temp mask");
        eq(2, syntheticSession.getPlayer().craftingRefundItems.size(), "synthetic refunds");
        eq(2, syntheticSession.getPlayer().oneTimeDialoguesSeen.size(), "synthetic dialogues");
        eq(true, syntheticSession.getPlayer().dead, "synthetic dead");
        eq(1234, syntheticSession.getPlayer().respawnTimer, "synthetic respawn timer");

        // Trailing zero blocks are ignored while decoding, but output stays canonical.
        byte[] padded = Arrays.copyOf(encrypted, encrypted.length + 48);
        EditorSession paddedSession = EditorSession.load(padded, "padded.plr");
        eq(48, paddedSession.getTrailingZeroBytes(), "padded trailing zeros");
        eq(encrypted.length, paddedSession.previewEncrypted().length, "padded output canonical");

        // Mobile 1.4.6 (v326) uses the same record layout/key and PKCS#7, with
        // a larger zero-byte trailer on real tablet saves (176 bytes for q.plr).
        PlayerSave mobile = makeSynthetic();
        mobile.version = 326;
        byte[] mobilePlain = PlayerSerializer.serialize(mobile);
        byte[] mobileCipher = PlrCodec.encrypt(mobilePlain, true);
        byte[] mobileFile = Arrays.copyOf(mobileCipher, mobileCipher.length + 160);
        EditorSession mobileSession = EditorSession.load(mobileFile, "mobile-326.plr");
        eq(326, mobileSession.getPlayer().version, "mobile version");
        eq(true, mobileSession.isPkcs7(), "mobile raw-mode flag");
        eq("PKCS7", mobileSession.getPaddingMode(), "mobile padding label");
        eq(160, mobileSession.getTrailingZeroBytes(), "mobile trailing zeros");
        eq(0, mobileSession.getOutputTrailingZeroBytes(), "mobile canonical output is compact");
        check(Arrays.equals(mobileCipher, mobileSession.previewEncrypted()),
                "unchanged mobile export equals its ciphertext prefix");
        mobileSession.getPlayer().name = "移动端测试";
        mobileSession.getPlayer().hairStyle = 99;
        mobileSession.markDirty();
        byte[] mobileOut = mobileSession.previewEncrypted();
        check(mobileOut.length % 16 == 0, "mobile edited file stays block aligned");
        check(mobileOut.length >= 16, "mobile edited file has content");
        PlayerSave mobileReload = PlayerParser.parse(PlrCodec.decrypt(mobileOut));
        eq(326, mobileReload.version, "mobile edited version");
        eq("移动端测试", mobileReload.name, "mobile edited name");
        eq(99, mobileReload.hairStyle, "mobile edited hair");
        eq(1L, mobileReload.fileRevision, "mobile edited revision");
        eq(0, mobileReload.trailer.length, "mobile synthetic has no trailer");
        mobileSession.markSaved();
        eq(false, mobileSession.isDirty(), "mobile markSaved clears dirty");
        mobileSession.resetUnsaved();
        eq("移动端测试", mobileSession.getPlayer().name, "mobile reset after save");

        if (args.length == 2) {
            byte[] realMobile = Files.readAllBytes(Path.of(args[1]));
            EditorSession realMobileSession = EditorSession.load(realMobile, "q.plr");
            eq(326, realMobileSession.getPlayer().version, "real mobile version");
            eq("q", realMobileSession.getPlayer().name, "real mobile name");
            eq(true, realMobileSession.isPkcs7(), "real mobile uses PKCS7");
            eq(176, realMobileSession.getTrailingZeroBytes(), "real mobile trailing zeros");
            eq(0, realMobileSession.getPlayer().trailer.length, "real mobile has no trailer");
            eq(100, realMobileSession.getPlayer().statLife, "real mobile life");
            eq(98, realMobileSession.getPlayer().hairStyle, "real mobile hair");
            check(Arrays.equals(
                            Arrays.copyOf(realMobile, realMobile.length - realMobileSession.getTrailingZeroBytes()),
                            realMobileSession.previewEncrypted()),
                    "real mobile unchanged export equals its legacy ciphertext prefix");
        }

        // Unsupported versions fail clearly instead of being guessed at.
        byte[] wrongVersion = Arrays.copyOf(syntheticPlain, syntheticPlain.length);
        wrongVersion[0] = (byte) 0x48; // 328
        expectFormatError(() -> PlayerParser.parse(wrongVersion));
        byte[] corrupt = encrypted.clone();
        corrupt[corrupt.length - 1] ^= 0x7f;
        expectFormatError(() -> EditorSession.load(corrupt, "corrupt.plr"));

        System.out.println("PASS: " + checks + " checks, including full-field round-trip and validation.");
    }

    private static PlayerSave makeSynthetic() {
        PlayerSave p = new PlayerSave();
        p.name = "合成测试 ✓";
        p.difficulty = 3;
        p.team = 2;
        p.playTimeTicks = 123456789012L;
        p.hairStyle = 227;
        p.hairDye = 12;
        p.hideVisibleAccessory[0] = true;
        p.hideVisibleAccessory[9] = true;
        p.hideMisc = 63;
        p.skinVariant = 9;
        p.statsSet(321, 400, 180, 200);
        p.extraAccessory = true;
        p.unlockedBiomeTorches = true;
        p.usingBiomeTorches = true;
        p.ateArtisanBread = true;
        p.reservedFlag = false;
        p.usedAegisCrystal = true;
        p.usedAegisFruit = true;
        p.usedArcaneCrystal = true;
        p.usedGalaxyPearl = true;
        p.usedGummyWorm = true;
        p.usedAmbrosia = true;
        p.downedDD2EventAnyDifficulty = true;
        p.taxMoney = 987654;
        p.deathsPve = 123;
        p.deathsPvp = 4;
        for (int i = 0; i < p.colors.length; i++) {
            p.colors[i] = new PlayerSave.Color(i * 10 + 1, i * 20 + 2, i * 30 + 3);
        }
        for (int i = 0; i < p.armor.length; i++) {
            p.armor[i] = new PlayerSave.Item(100 + i, 1, i % 98, i % 2 == 0, false);
        }
        for (int i = 0; i < p.dye.length; i++) {
            p.dye[i] = new PlayerSave.Item(1000 + i, 1, 0, i % 3 == 0, false);
        }
        for (int i = 0; i < p.inventory.length; i++) {
            p.inventory[i] = new PlayerSave.Item(200 + i, i == 54 ? 9999 : i + 1, i % 98, i % 2 == 1, true);
        }
        for (int i = 0; i < p.miscEquips.length; i++) {
            p.miscEquips[i] = new PlayerSave.Item(300 + i, 1, i, false, false);
            p.miscDyes[i] = new PlayerSave.Item(310 + i, 1, 0, false, false);
        }
        for (int i = 0; i < p.bank1.length; i++) {
            p.bank1[i] = new PlayerSave.Item(400 + i, i + 7, i % 98, false, true);
            p.bank2[i] = new PlayerSave.Item(500 + i, i + 8, i % 98, false, true);
            p.bank3[i] = new PlayerSave.Item(600 + i, i + 9, i % 98, false, true);
            p.bank4[i] = new PlayerSave.Item(700 + i, i + 10, i % 98, i % 2 == 0, true);
        }
        p.voidVaultInfo = 7;
        for (int i = 0; i < p.buffs.length; i++) {
            p.buffs[i].id = i % 3 == 0 ? i + 1 : 0;
            p.buffs[i].timeTicks = i % 3 == 0 ? 600 + i : 0;
        }
        PlayerSave.SpawnPoint a = new PlayerSave.SpawnPoint();
        a.x = 101; a.y = 202; a.worldId = 303; a.worldName = "世界一";
        PlayerSave.SpawnPoint b = new PlayerSave.SpawnPoint();
        b.x = -999; b.y = 0; b.worldId = -1; b.worldName = "World Two ✓";
        p.spawnPoints.add(a);
        p.spawnPoints.add(b);
        p.hotbarLocked = true;
        p.hideInfo[0] = true;
        p.hideInfo[12] = true;
        p.anglerQuestsFinished = 73;
        p.dpadRadialBindings[0] = 1;
        p.dpadRadialBindings[3] = -1;
        p.builderAccStatus[0] = 1;
        p.builderAccStatus[11] = 2;
        p.bartenderQuestLog = 9;
        p.dead = true;
        p.respawnTimer = 1234;
        p.lastSaveTime = -1234567890123L;
        p.golferScoreAccumulated = 6543;
        p.creativeHeaderFlag = false;
        PlayerSave.CreativeSacrifice s1 = new PlayerSave.CreativeSacrifice();
        s1.key = "Terraria/DirtBlock"; s1.value = 100;
        PlayerSave.CreativeSacrifice s2 = new PlayerSave.CreativeSacrifice();
        s2.key = "测试/物品"; s2.value = 999;
        p.creativeSacrifices.add(s1);
        p.creativeSacrifices.add(s2);
        p.temporaryItemMask = 0xf4;
        p.temporaryItems[0] = new PlayerSave.Item(42, 3, 4, false, true);
        p.temporaryItems[2] = new PlayerSave.Item(4956, 1, 82, false, true);
        p.journeyPowers.add(new PlayerSave.PowerEntry(0, 1));
        PlayerSave.PowerEntry floatPower = new PlayerSave.PowerEntry(8, Float.floatToIntBits(0.25f));
        p.journeyPowers.add(floatPower);
        p.journeyPowers.add(new PlayerSave.PowerEntry(13, 0));
        p.superCartBits = 3;
        p.currentLoadoutIndex = 2;
        for (int l = 0; l < p.loadouts.length; l++) {
            for (int i = 0; i < p.loadouts[l].armor.length; i++) {
                p.loadouts[l].armor[i] = new PlayerSave.Item(800 + l * 100 + i, i + 1, i % 98, i % 2 == 0, true);
            }
            for (int i = 0; i < p.loadouts[l].dye.length; i++) {
                p.loadouts[l].dye[i] = new PlayerSave.Item(1100 + l * 10 + i, 1, 0, i % 2 == 1, true);
            }
            for (int i = 0; i < p.loadouts[l].hide.length; i++) {
                p.loadouts[l].hide[i] = i % 2 == 0;
            }
        }
        p.voiceVariant = 2;
        p.voicePitchBits = Float.floatToIntBits(0.5f);
        p.craftingRefundItems.add(new PlayerSave.Item(42, 2, 0, false, true));
        p.craftingRefundItems.add(new PlayerSave.Item(73, 17, 0, false, true));
        p.oneTimeDialoguesSeen.add("你好，向导！");
        p.oneTimeDialoguesSeen.add("Dialogues/Test");
        return p;
    }

    private static void expectFormatError(ThrowingRunnable action) throws Exception {
        try {
            action.run();
        } catch (PlrFormatException expected) {
            checks++;
            return;
        }
        throw new AssertionError("expected PlrFormatException");
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError("FAILED: " + label);
        }
    }

    private static void eq(Object expected, Object actual, String label) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(label + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void near(float expected, float actual, String label) {
        checks++;
        if (Math.abs(expected - actual) > 0.00001f) {
            throw new AssertionError(label + ": expected " + expected + " but was " + actual);
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
