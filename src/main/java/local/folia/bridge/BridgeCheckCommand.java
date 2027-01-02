package local.folia.bridge;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.dre.brewery.BIngredients;
import com.dre.brewery.Brew;
import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.addons.AddonCommand;
import com.dre.brewery.configuration.files.Lang;
import com.dre.brewery.recipe.BCauldronRecipe;
import com.dre.brewery.recipe.BRecipe;
import com.dre.brewery.recipe.PluginItem;
import com.dre.brewery.recipe.RecipeItem;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.List;
import java.util.UUID;

/**
 * Admin diagnostic: /brewery bridgecheck
 * Shows the ingredient objects BreweryX actually parsed and checks sample ItemStacks.
 */
final class BridgeCheckCommand implements AddonCommand {
    private static final String ANY_DRAGON_FRUIT =
            "customcrops:pitaya|customcrops:pitaya_golden_star|customcrops:pitaya_silver_star";
    private static final String FARMERSDELIGHT_TOMATO = "farmersdelight:tomato";
    private static final String FARMERSDELIGHT_CABBAGE = "farmersdelight:cabbage";
    private static final String LEGACY_COOKERY_TOMATO = "kaleidoscopecookery:tomato";
    private static final UUID TEST_PLAYER_ID = UUID.fromString("5b601f2b-873c-47af-94a9-9447f9cb2c8d");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("11111111-2222-4333-8444-555555555555");
    private int passed;
    private int failed;
    private CommandSender output;
    private final GunpowderUnsealing unsealing;
    private final OneHitKillManager oneHitKill;
    private final QedGuardManager qedGuard;
    private final MaceSmashManager maceSmash;
    private final TieredEffectsManager tieredEffects;

    BridgeCheckCommand(GunpowderUnsealing unsealing, OneHitKillManager oneHitKill,
                       QedGuardManager qedGuard, MaceSmashManager maceSmash,
                       TieredEffectsManager tieredEffects) {
        this.unsealing = unsealing;
        this.oneHitKill = oneHitKill;
        this.qedGuard = qedGuard;
        this.maceSmash = maceSmash;
        this.tieredEffects = tieredEffects;
    }

    @Override
    public void execute(BreweryPlugin plugin, Lang lang, CommandSender sender, String command, String[] args) {
        output = sender;
        passed = 0;
        failed = 0;
        if (args != null && args.length > 1 && "live-unseal".equalsIgnoreCase(args[1])) {
            unsealing.runLiveSnapshotProbe(sender);
            return;
        }
        sender.sendMessage("[Bridge] BreweryX-CraftEngine-Bridge 配方自检");
        sender.sendMessage("[Bridge] 原始 custom_data 组件访问: "
                + (CraftEngineItemIds.rawAccessAvailable() ? "可用" : "不可用"));

        // Pure formatting checks for the optional half-year aging display. These
        // do not depend on which sample recipes are installed on the server.
        expect("陈酿显示：0.49 年尚未达到首个半年", AgingDisplay.halfYearNumber(0.49f) == null, true);
        expect("陈酿显示：0.50 年显示 0.5", "0.5".equals(AgingDisplay.halfYearNumber(0.50f)), true);
        expect("陈酿显示：0.99 年仍显示 0.5", "0.5".equals(AgingDisplay.halfYearNumber(0.99f)), true);
        expect("陈酿显示：1.00 年保留原版整年", "1".equals(AgingDisplay.halfYearNumber(1.00f)), true);
        expect("陈酿显示：1.49 年仍为 1", "1".equals(AgingDisplay.halfYearNumber(1.49f)), true);
        expect("陈酿显示：1.50 年显示 1.5", "1.5".equals(AgingDisplay.halfYearNumber(1.50f)), true);
        expect("陈酿显示：1.99 年仍显示 1.5", "1.5".equals(AgingDisplay.halfYearNumber(1.99f)), true);
        expect("陈酿显示：2.00 年回到整年 2", "2".equals(AgingDisplay.halfYearNumber(2.00f)), true);
        expect("陈酿显示：200.99 年显示 200.5", "200.5".equals(AgingDisplay.halfYearNumber(200.99f)), true);
        expect("陈酿显示：201.00 年保留原版数百年", AgingDisplay.halfYearNumber(201.00f) == null, true);
        expect("陈酿显示：非有限年龄不改写", AgingDisplay.halfYearNumber(Float.NaN) == null, true);

        // Exercise BreweryX's actual Lore writer on a disposable item stack.
        // Nothing is added to any player, inventory, barrel, or saved data.
        try {
            Brew syntheticBrew = new Brew(new BIngredients());
            syntheticBrew.setAgeTime(0.5f);
            ItemStack syntheticItem = new ItemStack(Material.POTION);
            PotionMeta syntheticMeta = (PotionMeta) syntheticItem.getItemMeta();
            boolean changed = AgingDisplay.applyAgeLine(syntheticBrew, syntheticMeta);
            List<String> writtenLore = syntheticMeta.getLore();
            expect("陈酿显示：真实 BreweryX Lore 写入 0.5 年",
                    changed && writtenLore != null
                            && writtenLore.stream().anyMatch(line -> line.contains("0.5")),
                    true);
            expect("陈酿显示：只改 Lore，不改 Brew 年龄",
                    syntheticBrew.getAgeTime() == 0.5f, true);

            syntheticBrew.setAgeTime(1.0f);
            PotionMeta wholeYearMeta = (PotionMeta) new ItemStack(Material.POTION).getItemMeta();
            expect("陈酿显示：整年年份交给 BreweryX 原版显示",
                    AgingDisplay.applyAgeLine(syntheticBrew, wholeYearMeta), false);
        } catch (Throwable t) {
            expect("陈酿显示：内存 Lore 自检异常: " + t.getClass().getSimpleName()
                    + ": " + t.getMessage(), true, false);
        }

        checkGunpowderUnsealing();
        checkOneHitKill();
        checkQedGuard();
        checkMaceSmash();
        checkTieredEffects();

        RecipeItem potionFromRecipe = inspectRecipe("普通酿造 douzhi", BRecipe.getById("douzhi") == null
                ? null : BRecipe.getById("douzhi").getIngredients(), "mcpotion", "poison");
        BCauldronRecipe douzhiCauldron = findCauldron("douzhi");
        RecipeItem cauldronPotion = inspectRecipe("锅酿 douzhi", douzhiCauldron == null
                ? null : douzhiCauldron.getIngredients(), "mcpotion", "poison");
        RecipeItem tomatoFromRecipe = inspectRecipe("普通酿造 vegetable_juice", BRecipe.getById("vegetable_juice") == null
                ? null : BRecipe.getById("vegetable_juice").getIngredients(),
                "craftengine", FARMERSDELIGHT_TOMATO);
        RecipeItem cabbageFromRecipe = inspectRecipe("普通酿造 vegetable_juice 卷心菜", BRecipe.getById("vegetable_juice") == null
                ? null : BRecipe.getById("vegetable_juice").getIngredients(),
                "craftengine", FARMERSDELIGHT_CABBAGE);
        BCauldronRecipe juiceCauldron = findCauldron("vegetable_juice");
        RecipeItem cauldronTomato = inspectRecipe("锅酿 vegetable_juice", juiceCauldron == null
                ? null : juiceCauldron.getIngredients(),
                "craftengine", FARMERSDELIGHT_TOMATO);
        RecipeItem cauldronCabbage = inspectRecipe("锅酿 vegetable_juice 卷心菜", juiceCauldron == null
                ? null : juiceCauldron.getIngredients(),
                "craftengine", FARMERSDELIGHT_CABBAGE);

        RecipeItem genericPoison = PluginItem.fromConfig("mcpotion", "poison");
        RecipeItem splashOnly = PluginItem.fromConfig("mcpotion", "splash_poison");
        RecipeItem lingeringOnly = PluginItem.fromConfig("mcpotion", "lingering_poison");
        RecipeItem longOnly = PluginItem.fromConfig("mcpotion", "long_poison");
        RecipeItem strongOnly = PluginItem.fromConfig("mcpotion", "strong_poison");
        RecipeItem genericStrength = PluginItem.fromConfig("mcpotion", "strength");
        RecipeItem strongStrengthOnly = PluginItem.fromConfig("mcpotion", "strong_strength");
        RecipeItem legacyCookeryTomato = PluginItem.fromConfig("craftengine", LEGACY_COOKERY_TOMATO);
        RecipeItem farmerTomatoOnly = PluginItem.fromConfig("craftengine", FARMERSDELIGHT_TOMATO);
        RecipeItem bothTomatoes = PluginItem.fromConfig("craftengine",
                FARMERSDELIGHT_TOMATO + "|" + LEGACY_COOKERY_TOMATO);

        if (tomatoFromRecipe != null && cabbageFromRecipe != null
                && cauldronTomato != null && cauldronCabbage != null
                && legacyCookeryTomato != null && genericPoison != null
                && genericStrength != null && strongStrengthOnly != null
                && potionFromRecipe != null && cauldronPotion != null
                && farmerTomatoOnly != null && bothTomatoes != null) {
            // Regression for v1.1.0: real CraftEngine items put the id at the root of
            // minecraft:custom_data, so their Bukkit PDC does NOT contain this key.
            // These samples reproduce the real raw component, not the old nested PDC.
            ItemStack realTomato = CraftEngineItemIds.withRawId(Material.COOKED_BEEF, FARMERSDELIGHT_TOMATO);
            expect("回归样本的ID位于 custom_data 根层（不是Bukkit PDC）",
                    FARMERSDELIGHT_TOMATO.equals(CraftEngineItemIds.rawId(realTomato))
                            && CraftEngineItemIds.persistentId(realTomato) == null, true);
            expect("真实组件形态的农夫乐事番茄（按 craftengine:id）", tomatoFromRecipe.matches(realTomato), true);
            expect("改过显示名的农夫乐事番茄也能识别",
                    tomatoFromRecipe.matches(renamedCraftEngineItem(Material.COOKED_BEEF,
                            FARMERSDELIGHT_TOMATO, "随便改个名字")), true);
            expect("锅酿配方解析后的农夫乐事番茄同样识别", cauldronTomato.matches(realTomato), true);
            ItemStack realCabbage = CraftEngineItemIds.withRawId(Material.COOKED_BEEF, FARMERSDELIGHT_CABBAGE);
            expect("普通酿造配方解析后的农夫乐事卷心菜识别真实组件",
                    cabbageFromRecipe.matches(realCabbage), true);
            expect("锅酿配方解析后的农夫乐事卷心菜识别真实组件",
                    cauldronCabbage.matches(realCabbage), true);
            expect("农夫乐事番茄与卷心菜不会互相冒充",
                    !tomatoFromRecipe.matches(realCabbage) && !cabbageFromRecipe.matches(realTomato), true);
            expect("普通熟牛肉不能冒充农夫乐事蔬菜",
                    !tomatoFromRecipe.matches(new ItemStack(Material.COOKED_BEEF))
                            && !cabbageFromRecipe.matches(new ItemStack(Material.COOKED_BEEF)), true);
            expect("旧的森罗番茄ID不能冒充农夫乐事番茄",
                    farmerTomatoOnly.matches(CraftEngineItemIds.withRawId(Material.COOKED_BEEF,
                            LEGACY_COOKERY_TOMATO)), false);
            expect("旧版自检的嵌套PDC样本仍可读取",
                    tomatoFromRecipe.matches(craftEnginePaperInPdc(FARMERSDELIGHT_TOMATO)), true);
            expect("新的农夫乐事番茄配置不再接受没有CraftEngine ID的改名苹果",
                    farmerTomatoOnly.matches(renamedApple("番茄")), false);

            // Keep regression coverage for the legacy KaleidoscopeCookery ID when a recipe
            // explicitly configures it. The configured Farmer's Delight ID has no such alias.
            ItemStack rawCookeryTomato = CraftEngineItemIds.withRawId(Material.PAPER, LEGACY_COOKERY_TOMATO);
            expect("旧森罗番茄配置仍识别根层 custom_data 的真实ID",
                    legacyCookeryTomato.matches(rawCookeryTomato), true);
            expect("旧森罗番茄配置仍兼容之前发放的改名苹果番茄",
                    legacyCookeryTomato.matches(renamedApple("番茄")), true);
            expect("旧森罗番茄配置拒绝普通苹果",
                    legacyCookeryTomato.matches(new ItemStack(Material.APPLE)), false);
            expect("番茄OR列表：真实农夫乐事番茄匹配",
                    bothTomatoes.matches(realTomato), true);
            expect("番茄OR列表：真实森罗物语番茄匹配",
                    bothTomatoes.matches(rawCookeryTomato), true);
            expect("番茄OR列表：仍兼容之前发放的改名苹果番茄",
                    bothTomatoes.matches(renamedApple("番茄")), true);
            expect("番茄OR列表：拒绝没有CraftEngine ID的普通纸",
                    bothTomatoes.matches(new ItemStack(Material.PAPER)), false);

            ItemStack poisonRenamed = potion(Material.POTION, PotionType.POISON, "完全无关的名字");
            expect("剧毒药水：看真实效果，不看显示名", potionFromRecipe.matches(poisonRenamed), true);
            expect("锅酿配方也识别真实剧毒药水", cauldronPotion.matches(poisonRenamed), true);
            expect("仅改名成剧毒药水的治疗药水不匹配",
                    genericPoison.matches(potion(Material.POTION, PotionType.HEALING, "剧毒药水")), false);
            expect("喷溅型剧毒药水匹配通用 poison",
                    genericPoison.matches(potion(Material.SPLASH_POTION, PotionType.POISON, null)), true);
            expect("滞留型剧毒药水匹配通用 poison",
                    genericPoison.matches(potion(Material.LINGERING_POTION, PotionType.POISON, null)), true);
            expect("仅喷溅型 matcher 接受喷溅毒药",
                    splashOnly != null && splashOnly.matches(potion(Material.SPLASH_POTION, PotionType.POISON, null)), true);
            expect("仅喷溅型 matcher 拒绝普通毒药",
                    splashOnly != null && splashOnly.matches(potion(Material.POTION, PotionType.POISON, null)), false);
            expect("仅滞留型 matcher 接受滞留毒药",
                    lingeringOnly != null && lingeringOnly.matches(
                            potion(Material.LINGERING_POTION, PotionType.POISON, null)), true);
            expect("long_poison 接受延长版",
                    longOnly != null && longOnly.matches(potion(Material.POTION, PotionType.LONG_POISON, null)), true);
            expect("long_poison 拒绝普通毒药",
                    longOnly != null && longOnly.matches(potion(Material.POTION, PotionType.POISON, null)), false);
            expect("strong_poison 接受增强版",
                    strongOnly != null && strongOnly.matches(potion(Material.POTION, PotionType.STRONG_POISON, null)), true);
            expect("strong_poison 拒绝普通毒药",
                    strongOnly != null && strongOnly.matches(potion(Material.POTION, PotionType.POISON, null)), false);
            ItemStack customEffect = new ItemStack(Material.POTION);
            PotionMeta customMeta = (PotionMeta) customEffect.getItemMeta();
            customMeta.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 100, 0), true);
            customEffect.setItemMeta(customMeta);
            expect("自定义效果含 POISON 的药水也匹配通用 poison", genericPoison.matches(customEffect), true);

            // Event recipe uses the real Strength II potion as an ingredient.
            // A renamed Healing potion or normal Strength I must never satisfy it.
            expect("力量药水：通用 strength 识别真实力量II，不看显示名",
                    genericStrength.matches(potion(Material.POTION, PotionType.STRONG_STRENGTH, "随便改名")), true);
            expect("力量药水：仅改名成力量II的治疗药水不匹配",
                    genericStrength.matches(potion(Material.POTION, PotionType.HEALING, "力量II")), false);
            expect("力量药水：strong_strength 只接受增强版 STRONG_STRENGTH",
                    strongStrengthOnly.matches(potion(Material.POTION, PotionType.STRONG_STRENGTH, null))
                            && !strongStrengthOnly.matches(potion(Material.POTION, PotionType.STRENGTH, null)), true);
            expect("力量药水：通用 strength 也识别喷溅型延长力量药水",
                    genericStrength.matches(potion(Material.SPLASH_POTION, PotionType.LONG_STRENGTH, null)), true);
            ItemStack customStrength = new ItemStack(Material.POTION);
            PotionMeta customStrengthMeta = (PotionMeta) customStrength.getItemMeta();
            customStrengthMeta.addCustomEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0), true);
            customStrength.setItemMeta(customStrengthMeta);
            expect("力量药水：自定义效果含 STRENGTH 的药水匹配通用 strength",
                    genericStrength.matches(customStrength), true);
        }

        PluginItem anyDragonFruit = PluginItem.fromConfig("craftengine", ANY_DRAGON_FRUIT);
        PluginItem ordinaryDragonFruitOnly = PluginItem.fromConfig("craftengine", "customcrops:pitaya");
        if (anyDragonFruit != null && ordinaryDragonFruitOnly != null) {
            expect("多ID写法匹配普通火龙果",
                    anyDragonFruit.matches(craftEngineApple("customcrops:pitaya")), true);
            expect("多ID写法匹配金星火龙果",
                    anyDragonFruit.matches(craftEngineApple("customcrops:pitaya_golden_star")), true);
            expect("多ID写法匹配银星火龙果",
                    anyDragonFruit.matches(craftEngineApple("customcrops:pitaya_silver_star")), true);
            expect("多ID写法拒绝未列出的种子ID",
                    anyDragonFruit.matches(craftEngineApple("customcrops:pitaya_seeds")), false);
            expect("多ID写法拒绝仅名字相同的普通苹果",
                    anyDragonFruit.matches(renamedApple("火龙果")), false);
            expect("旧单ID写法不自动接受银星火龙果",
                    ordinaryDragonFruitOnly.matches(craftEngineApple("customcrops:pitaya_silver_star")), false);
        }

        PluginItem headByName = PluginItem.fromConfig("playerhead", "MLS_LBBH");
        PluginItem headByLowerName = PluginItem.fromConfig("playerhead", "mls_lbbh");
        PluginItem headByUuid = PluginItem.fromConfig("playerhead", TEST_PLAYER_ID.toString());
        PluginItem headAlternatives = PluginItem.fromConfig("playerhead", "Somebody|MLS_LBBH");
        if (headByName != null && headByLowerName != null && headByUuid != null && headAlternatives != null) {
            ItemStack ownerHead = playerHead(TEST_PLAYER_ID, "MLS_LBBH");
            ItemStack otherHead = playerHead(OTHER_PLAYER_ID, "Somebody");
            expect("playerhead：按玩家名匹配具体玩家头", headByName.matches(ownerHead), true);
            expect("playerhead：玩家名不区分大小写", headByLowerName.matches(ownerHead), true);
            expect("playerhead：按 UUID 匹配具体玩家头", headByUuid.matches(ownerHead), true);
            expect("playerhead：竖线列表接受列出的任一玩家",
                    headAlternatives.matches(ownerHead) && headAlternatives.matches(otherHead), true);
            expect("playerhead：拒绝另一位玩家的头", headByName.matches(otherHead), false);
            expect("playerhead：拒绝仅冒用显示名的其他人头颅",
                    headByName.matches(renamedHead(OTHER_PLAYER_ID, "Somebody", "MLS_LBBH")), false);
            expect("playerhead：拒绝没有主人档案的普通玩家头",
                    headByName.matches(new ItemStack(Material.PLAYER_HEAD)), false);
            expect("playerhead：拒绝其他生物头颅",
                    headByName.matches(new ItemStack(Material.ZOMBIE_HEAD)), false);
            expect("playerhead：拒绝改为玩家名的纸张", headByName.matches(renamedPaper("MLS_LBBH")), false);
            expect("playerhead：UUID 写法不接受另一玩家的头",
                    headByUuid.matches(playerHead(OTHER_PLAYER_ID, "MLS_LBBH")), false);
        }

        // BreweryX passes the subcommand name itself in args[0].
        // Optional: /brewery bridgecheck <recipeId> verifies the matcher actually loaded from
        // recipes.yml and/or cauldron.yml, rather than only a freshly constructed test matcher.
        if (args.length > 1) {
            boolean foundPlayerHead = checkLoadedPlayerHeadMatchers(args[1]);
            if (!foundPlayerHead) {
                checkLoadedDragonFruitMatcher(args[1]);
            }
        }

        sender.sendMessage("[Bridge] 自检完成: " + passed + " 通过, " + failed + " 失败");
        // RCON replies are bounded in size, so always leave the totals in the
        // server log as well. This keeps the result verifiable from the console.
        plugin.getLogger().info("[Bridge] bridgecheck completed: passed=" + passed + ", failed=" + failed);
        if (failed > 0) {
            plugin.getLogger().warning("[Bridge] bridgecheck failed=" + failed + ", passed=" + passed);
        }
    }

    private boolean checkLoadedPlayerHeadMatchers(String recipeId) {
        BRecipe normal = BRecipe.getById(recipeId);
        BCauldronRecipe cauldron = findCauldron(recipeId);
        boolean found = false;
        if (normal != null) {
            found |= checkPlayerHeadIngredients("普通酿造 " + recipeId, normal.getIngredients());
        }
        if (cauldron != null) {
            found |= checkPlayerHeadIngredients("锅酿 " + recipeId, cauldron.getIngredients());
        }
        return found;
    }

    /**
     * Exercises the snapshot/unseal path entirely in memory. No player,
     * brewing stand, inventory or world data is touched here.
     */
    private void checkGunpowderUnsealing() {
        try {
            BRecipe recipe = BRecipe.getById("vegetable_juice");
            if (recipe == null) {
                expect("解封自检需要已加载的 vegetable_juice 配方", true, false);
                return;
            }
            Brew original = new Brew(9, 3, recipe, new BIngredients());
            original.setAgeTime(1.5f);
            original.setDistillRuns((byte) 1);
            original.setWood(com.dre.brewery.BarrelWoodType.OAK);
            ItemStack bottle = original.createItem(null, false, null);
            byte[] rawBeforeSeal = null;
            ItemMeta beforeSealMeta = bottle.getItemMeta();
            if (beforeSealMeta != null) {
                rawBeforeSeal = beforeSealMeta.getPersistentDataContainer()
                        .get(unsealing.brewDataKey(), PersistentDataType.BYTE_ARRAY);
            }
            ItemStack ordinaryUnsealed = original.createItem(null, false, null);
            original.seal(bottle, null);
            // With unsealing disabled the SEAL listener deliberately stores
            // nothing. Exercise the restore path with the same original data
            // attached to the disposable bottle, so other checks stay valid.
            if (!unsealing.isEnabled() && snapshotOf(bottle) == null
                    && rawBeforeSeal != null && rawBeforeSeal.length > 0) {
                PotionMeta meta = (PotionMeta) bottle.getItemMeta();
                meta.getPersistentDataContainer().set(unsealing.snapshotKey(), PersistentDataType.BYTE_ARRAY,
                        rawBeforeSeal.clone());
                bottle.setItemMeta(meta);
            }
            byte[] snapshot = snapshotOf(bottle);
            expect(unsealing.isEnabled()
                            ? "解封：触发 SEAL 时保存了原件快照"
                            : "解封：功能关闭时测试夹具保留原件快照",
                    snapshot != null && snapshot.length > 0, true);
            Brew sealed = Brew.get(bottle);
            expect("解封：密封后的物品确实被 BreweryX 标记为 stripped",
                    sealed != null && sealed.isStripped(), true);
            expect("解封：空瓶槽和非药水物品不会被当作密封瓶（避免 Brew.get(null) 异常）",
                    !GunpowderUnsealing.isSealedBottle(null)
                            && !GunpowderUnsealing.isSealedBottle(new ItemStack(Material.STONE))
                            && GunpowderUnsealing.isSealedBottle(bottle), true);

            GunpowderUnsealing.RestoreResult full = unsealing.restore(bottle);
            expect("解封：有新快照的瓶恢复为 FULL", full.outcome() == GunpowderUnsealing.Outcome.FULL, true);
            ItemStack restored = full.item();
            Brew restoredBrew = Brew.get(restored);
            expect("解封：快照恢复后不再是密封瓶",
                    restoredBrew != null && !restoredBrew.isStripped() && !restoredBrew.isImmutable(), true);
            expect("解封：快照保留密封前的品质",
                    restoredBrew != null && restoredBrew.getQuality() == 9, true);
            expect("解封：快照保留密封前的陈酿时间",
                    restoredBrew != null && Math.abs(restoredBrew.getAgeTime() - 1.5f) < 0.0001f, true);
            expect("解封：快照保留密封前的木桶材质",
                    restoredBrew != null && restoredBrew.getWood() == com.dre.brewery.BarrelWoodType.OAK, true);
            expect("解封：恢复后的物品不再带内部快照",
                    restored != null && restored.getItemMeta() != null
                            && !restored.getItemMeta().getPersistentDataContainer()
                                    .has(unsealing.snapshotKey(), PersistentDataType.BYTE_ARRAY), true);

            // Simulate a bottle sealed before this addon existed: remove its
            // snapshot, leave only the stripped data BreweryX really stores.
            ItemStack legacy = bottle.clone();
            PotionMeta legacyMeta = (PotionMeta) legacy.getItemMeta();
            legacyMeta.getPersistentDataContainer().remove(unsealing.snapshotKey());
            legacy.setItemMeta(legacyMeta);
            GunpowderUnsealing.RestoreResult partial = unsealing.restore(legacy);
            expect("解封：没有快照的旧密封瓶只能部分恢复",
                    partial.outcome() == GunpowderUnsealing.Outcome.PARTIAL, true);
            Brew partialBrew = Brew.get(partial.item());
            expect("解封：旧瓶部分恢复后可以使用但不再是密封状态",
                    partialBrew != null && !partialBrew.isStripped() && !partialBrew.isImmutable(), true);
            expect("解封：旧瓶部分恢复保留原有配方",
                    partialBrew != null && partialBrew.getCurrentRecipe() != null
                            && "vegetable_juice".equalsIgnoreCase(partialBrew.getCurrentRecipe().getId()), true);

            GunpowderUnsealing.RestoreResult notSealed = unsealing.restore(ordinaryUnsealed);
            expect("解封：普通未密封酒不触发恢复", notSealed.outcome() == GunpowderUnsealing.Outcome.FAILED, true);
            expect("解封残留：失败时不产生替代物品", notSealed.item() == null, true);
            expect("解封：成功后整组火药原样留在酿造台，不消耗、不返还也不掉落",
                    GunpowderUnsealing.gunpowderRetained(64) == 64
                            && GunpowderUnsealing.gunpowderRetained(3) == 3
                            && GunpowderUnsealing.gunpowderRetained(1) == 1
                            && GunpowderUnsealing.gunpowderRetained(0) == 0
                            && GunpowderUnsealing.gunpowderRetained(-2) == 0, true);
        } catch (Throwable t) {
            expect("解封：内存自检异常: " + t.getClass().getSimpleName() + ": " + t.getMessage(), true, false);
        }
    }

    private byte[] snapshotOf(ItemStack bottle) {
        if (bottle == null || bottle.getItemMeta() == null) {
            return null;
        }
        return bottle.getItemMeta().getPersistentDataContainer()
                .get(unsealing.snapshotKey(), PersistentDataType.BYTE_ARRAY);
    }

    /**
     * Side-effect-free checks for the one-hit-kill state rules. They do not
     * grant a real player a kill or touch any world/inventory data.
     */
    private void checkOneHitKill() {
        expect("秒杀：1～60秒时长范围会钳制输入",
                OneHitKillManager.clampSeconds(-5) == 1
                        && OneHitKillManager.clampSeconds(0) == 1
                        && OneHitKillManager.clampSeconds(4) == 4
                        && OneHitKillManager.clampSeconds(61) == 60, true);
        expect("秒杀：配置中的0关闭档位，正数限制在1～60秒",
                OneHitKillManager.normalizeDuration(0) == 0
                        && OneHitKillManager.normalizeDuration(-3) == 0
                        && OneHitKillManager.normalizeDuration(61) == 60, true);
        expect("秒杀：品质档位沿用BreweryX的0-3/4-7/8-10分段",
                OneHitKillManager.tierIndex(0) == 0
                        && OneHitKillManager.tierIndex(3) == 0
                        && OneHitKillManager.tierIndex(4) == 1
                        && OneHitKillManager.tierIndex(7) == 1
                        && OneHitKillManager.tierIndex(8) == 2
                        && OneHitKillManager.tierIndex(10) == 2, true);
        expect("秒杀：老吴默认档位映射为劣质3秒、普通4秒、极品5秒",
                OneHitKillManager.selectDuration(OneHitKillManager.DEFAULT_LAOWU_DURATIONS, 0) == 3
                        && OneHitKillManager.selectDuration(OneHitKillManager.DEFAULT_LAOWU_DURATIONS, 5) == 4
                        && OneHitKillManager.selectDuration(OneHitKillManager.DEFAULT_LAOWU_DURATIONS, 10) == 5, true);
        expect("秒杀：全零档位或空配置不会授予",
                OneHitKillManager.selectDuration(new int[]{0, 0, 0}, 5) == 0
                        && OneHitKillManager.selectDuration(null, 5) == 0, true);
        expect("秒杀：到期边界后立即失效（等于到期时刻仍有效）",
                !OneHitKillManager.expired(1000L, 1000L)
                        && OneHitKillManager.expired(1000L, 1001L), true);
        if (BridgeBuildProfile.ONE_HIT_KILL_LOCKED_OFF) {
            expect("土豆特供版：桥接秒杀在运行时被强制关闭，且不加载任何授予档位",
                    !oneHitKill.isEnabled() && oneHitKill.configuredRecipeCount() == 0, true);
            output.sendMessage("[Bridge] 此 JAR 为土豆特供版：单次秒杀固定关闭，原生秒杀由 BreweryX 核心负责。");
        } else {
            output.sendMessage("[Bridge] 秒杀配置: " + (oneHitKill.isEnabled() ? "启用" : "关闭")
                    + "，已载入配方数=" + oneHitKill.configuredRecipeCount()
                    + "；这些配置只影响实际饮酒，不会修改酿造配方。");
        }
    }

    /**
     * Side-effect-free checks for the Q.E.D. guard state rules. No player is
     * granted a real guard and no damage or inventory data is touched.
     */
    private void checkQedGuard() {
        expect("证毕守护：1～60秒时长范围会钳制输入",
                QedGuardManager.clampSeconds(-5) == 1
                        && QedGuardManager.clampSeconds(0) == 1
                        && QedGuardManager.clampSeconds(6) == 6
                        && QedGuardManager.clampSeconds(61) == 60, true);
        expect("证毕守护：Q.E.D.默认档位为3/6/10秒",
                OneHitKillManager.selectDuration(QedGuardManager.DEFAULT_QED_DURATIONS, 0) == 3
                        && OneHitKillManager.selectDuration(QedGuardManager.DEFAULT_QED_DURATIONS, 5) == 6
                        && OneHitKillManager.selectDuration(QedGuardManager.DEFAULT_QED_DURATIONS, 10) == 10, true);
        expect("证毕守护：致死判定含等于生命值的边界",
                QedGuardManager.isFatal(7.0D, 7.0D)
                        && QedGuardManager.isFatal(8.0D, 7.0D)
                        && !QedGuardManager.isFatal(6.99D, 7.0D)
                        && !QedGuardManager.isFatal(1.0D, 0.0D), true);
        expect("证毕守护：到期边界后立即失效（等于到期时刻仍有效）",
                !QedGuardManager.expired(1000L, 1000L)
                        && QedGuardManager.expired(1000L, 1001L), true);
        expect("证毕守护：动作栏倒计时按真实剩余毫秒向上取整，并在到期后归零",
                QedGuardManager.remainingSeconds(1000L, 0L) == 1
                        && QedGuardManager.remainingSeconds(1001L, 0L) == 2
                        && QedGuardManager.remainingSeconds(1300L, 500L) == 1
                        && QedGuardManager.remainingSeconds(1000L, 1000L) == 0
                        && QedGuardManager.remainingSeconds(1000L, 1001L) == 0, true);
        expect("证毕守护：新管理器没有预置状态且空UUID不生效",
                qedGuard.isEnabled() && qedGuard.activeCount() == 0 && !qedGuard.isActive(null), true);
        output.sendMessage("[Bridge] Q.E.D. 守护「不灭论证」: "
                + (qedGuard.isEnabled() ? "启用" : "关闭")
                + "，命令=/brewery qedguard <玩家> <秒数>；单次抵消致命伤害并回满生命。");
    }

    /**
     * Side-effect-free checks for the opt-in event mace buff. No player is
     * granted the buff and no real combat event is fired here. Live combat is
     * verified separately with two consenting players and a configured brew.
     */
    private void checkMaceSmash() {
        expect("五号化合物：1～180秒时长范围会钳制输入",
                MaceSmashManager.clampSeconds(-5) == 1
                        && MaceSmashManager.clampSeconds(0) == 1
                        && MaceSmashManager.clampSeconds(30) == 30
                        && MaceSmashManager.clampSeconds(180) == 180
                        && MaceSmashManager.clampSeconds(181) == 180, true);
        expect("五号化合物：配置中的0关闭，正数限制在1～180秒",
                MaceSmashManager.normalizeDuration(0) == 0
                        && MaceSmashManager.normalizeDuration(-3) == 0
                        && MaceSmashManager.normalizeDuration(180) == 180
                        && MaceSmashManager.normalizeDuration(300) == 180, true);
        expect("五号化合物：品质0～3、4～7、8～10分别对应劣、良、优三档",
                MaceSmashManager.tierIndex(0) == 0
                        && MaceSmashManager.tierIndex(3) == 0
                        && MaceSmashManager.tierIndex(4) == 1
                        && MaceSmashManager.tierIndex(7) == 1
                        && MaceSmashManager.tierIndex(8) == 2
                        && MaceSmashManager.tierIndex(10) == 2, true);
        int[] compound5Durations = {60, 120, 180};
        expect("五号化合物：三档时长分别读取60、120、180秒，缺档为0且越界会钳制",
                MaceSmashManager.selectDuration(compound5Durations, 0) == 60
                        && MaceSmashManager.selectDuration(compound5Durations, 3) == 60
                        && MaceSmashManager.selectDuration(compound5Durations, 4) == 120
                        && MaceSmashManager.selectDuration(compound5Durations, 7) == 120
                        && MaceSmashManager.selectDuration(compound5Durations, 8) == 180
                        && MaceSmashManager.selectDuration(compound5Durations, 10) == 180
                        && MaceSmashManager.selectDuration(new int[]{60, 0, 180}, 5) == 0
                        && MaceSmashManager.selectDuration(new int[]{60, 300, 180}, 5) == 180
                        && MaceSmashManager.selectDuration(null, 8) == 0, true);
        expect("五号化合物：激活、倒计时与PVP关闭提示统一使用#ffc857",
                MaceSmashManager.EVENT_COLOR.value() == 0xffc857, true);
        expect("五号化合物：下落3格以上的落地音效使用原版风爆重锤音效",
                !MaceSmashManager.usesWindBurstImpact(-1.0D)
                        && !MaceSmashManager.usesWindBurstImpact(1.5D)
                        && !MaceSmashManager.usesWindBurstImpact(2.999D)
                        && MaceSmashManager.usesWindBurstImpact(3.0D)
                        && MaceSmashManager.usesWindBurstImpact(10.0D)
                        && MaceSmashManager.WIND_BURST_SOUND_VOLUME == 4.0F
                        && MaceSmashManager.WIND_BURST_SOUND_PITCH == 1.0F
                        && !MaceSmashManager.usesWindBurstImpact(Double.NaN), true);
        expect("五号化合物：冷却0恢复默认2秒，其余限制在250～30000毫秒",
                MaceSmashManager.normalizeCooldownMillis(0L) == 2000L
                        && MaceSmashManager.normalizeCooldownMillis(-1L) == 2000L
                        && MaceSmashManager.normalizeCooldownMillis(100L) == 250L
                        && MaceSmashManager.normalizeCooldownMillis(1500L) == 1500L
                        && MaceSmashManager.normalizeCooldownMillis(30001L) == 30000L, true);
        expect("五号化合物：重锤加成受基础值、下落距离和上限约束",
                MaceSmashManager.smashBonus(6.0D, 2.0D, 18.0D, 0.0D) == 6.0D
                        && MaceSmashManager.smashBonus(6.0D, 2.0D, 18.0D, 5.0D) == 16.0D
                        && MaceSmashManager.smashBonus(6.0D, 2.0D, 18.0D, 20.0D) == 24.0D
                        && MaceSmashManager.smashBonus(6.0D, 2.0D, 18.0D, -1.0D) == 6.0D
                        && MaceSmashManager.smashBonus(6.0D, 2.0D, 18.0D, Double.NaN) == 6.0D
                        && MaceSmashManager.smashBonus(60.0D, 99.0D, 99.0D, 100.0D) == 40.0D, true);
        expect("五号化合物：到期与冷却边界均按绝对毫秒判断",
                !MaceSmashManager.expired(1000L, 1000L)
                        && MaceSmashManager.expired(1000L, 1001L)
                        && !MaceSmashManager.cooldownReady(1000L, 999L)
                        && MaceSmashManager.cooldownReady(1000L, 1000L)
                        && MaceSmashManager.remainingSeconds(1001L, 0L) == 2
                        && MaceSmashManager.remainingSeconds(1000L, 1000L) == 0, true);
        expect("五号化合物：新管理器没有预置状态且空UUID不生效",
                maceSmash.activeCount() == 0 && !maceSmash.isActive(null), true);
        output.sendMessage("[Bridge] 活动酒命中特效「五号化合物·重锤震荡」: "
                + (maceSmash.isEnabled() ? "启用" : "关闭")
                + "，已载入配方数=" + maceSmash.configuredRecipeCount()
                + "；仅改原伤害事件，PVP关闭时只播放音效。");
    }

    /**
     * Pure parsing/tier checks for the generic tiered-effects feature. No
     * player is affected and no live recipe is required for these checks.
     */
    private void checkTieredEffects() {
        PotionEffect strength = TieredEffectsManager.parseEffect("STRENGTH/2/60");
        expect("分段药效：STRENGTH/2/60 解析为2级1200刻有限效果",
                strength != null && strength.getType().equals(PotionEffectType.STRENGTH)
                        && strength.getAmplifier() == 1 && strength.getDuration() == 1200
                        && !strength.isInfinite(), true);
        PotionEffect wither = TieredEffectsManager.parseEffect("WITHER/1/infinite");
        expect("分段药效：WITHER/1/infinite 解析为无限时长1级凋零",
                wither != null && wither.getType().equals(PotionEffectType.WITHER)
                        && wither.getAmplifier() == 0 && wither.isInfinite(), true);
        PotionEffect namespaced = TieredEffectsManager.parseEffect("minecraft:regeneration/3/300");
        expect("分段药效：命名空间与3级300秒解析正确",
                namespaced != null && namespaced.getType().equals(PotionEffectType.REGENERATION)
                        && namespaced.getAmplifier() == 2 && namespaced.getDuration() == 6000, true);
        expect("分段药效：+ / ++ / +++ 对应品质0～3、4～7、8～10",
                TieredEffectsManager.tierIndex(0) == 0
                        && TieredEffectsManager.tierIndex(3) == 0
                        && TieredEffectsManager.tierIndex(4) == 1
                        && TieredEffectsManager.tierIndex(7) == 1
                        && TieredEffectsManager.tierIndex(8) == 2
                        && TieredEffectsManager.tierIndex(10) == 2, true);
        expect("分段药效：未知类型、非法等级和零时长被拒绝",
                TieredEffectsManager.parseEffect("NOT_AN_EFFECT/1/60") == null
                        && TieredEffectsManager.parseEffect("WITHER/0/60") == null
                        && TieredEffectsManager.parseEffect("WITHER/1/0") == null
                        && TieredEffectsManager.parseEffect("WITHER/1/60/extra") == null, true);
        output.sendMessage("[Bridge] 分段原生药水效果: "
                + (tieredEffects.isEnabled() ? "启用" : "关闭")
                + "，已载入配方数=" + tieredEffects.configuredRecipeCount()
                + "；固定档位、支持无限时长、不需要服务器指令。");
    }

    private boolean checkPlayerHeadIngredients(String label, List<RecipeItem> ingredients) {
        boolean found = false;
        for (RecipeItem ingredient : ingredients) {
            if (!(ingredient instanceof PluginItem pluginItem)
                    || !"playerhead".equalsIgnoreCase(pluginItem.getPlugin())) {
                continue;
            }
            found = true;
            String token = pluginItem.getPlugin() + ":" + pluginItem.getItemId();
            output.sendMessage("[Bridge] " + label + " 原料: " + token + " x" + ingredient.getAmount());
            for (String candidate : pluginItem.getItemId().split("\\|", -1)) {
                String wanted = candidate.trim();
                if (wanted.isEmpty()) {
                    continue;
                }
                UUID wantedId = parseUuid(wanted);
                ItemStack matching = wantedId == null
                        ? playerHead(TEST_PLAYER_ID, wanted)
                        : playerHead(wantedId, "MatcherHead");
                expect(label + "：已加载的 playerhead:" + wanted + " 接受对应玩家头",
                        pluginItem.matches(matching), true);
            }
            expect(label + "：已加载的 playerhead 拒绝无关玩家头",
                    pluginItem.matches(playerHead(OTHER_PLAYER_ID, "OtherHead")), false);
        }
        return found;
    }

    private void checkLoadedDragonFruitMatcher(String recipeId) {
        BRecipe normal = BRecipe.getById(recipeId);
        BCauldronRecipe cauldron = findCauldron(recipeId);
        boolean found = false;
        if (normal != null) {
            found = true;
            verifyLoadedMatcher("普通酿造 " + recipeId,
                    inspectRecipe("普通酿造 " + recipeId + " 的已加载OR原料",
                            normal.getIngredients(), "craftengine", ANY_DRAGON_FRUIT));
        }
        if (cauldron != null) {
            found = true;
            verifyLoadedMatcher("锅酿 " + recipeId,
                    inspectRecipe("锅酿 " + recipeId + " 的已加载OR原料",
                            cauldron.getIngredients(), "craftengine", ANY_DRAGON_FRUIT));
        }
        if (!found) {
            output.sendMessage("[Bridge] 找不到用于OR检查的配方: " + recipeId
                    + "（需存在于 recipes.yml 或 cauldron.yml）");
            failed++;
        }
    }

    private void verifyLoadedMatcher(String label, RecipeItem configured) {
        if (configured == null) return;
        expect(label + "：已加载匹配器接受普通火龙果",
                configured.matches(craftEngineApple("customcrops:pitaya")), true);
        expect(label + "：已加载匹配器接受金星火龙果",
                configured.matches(craftEngineApple("customcrops:pitaya_golden_star")), true);
        expect(label + "：已加载匹配器接受银星火龙果",
                configured.matches(craftEngineApple("customcrops:pitaya_silver_star")), true);
        expect(label + "：已加载匹配器拒绝种子",
                configured.matches(craftEngineApple("customcrops:pitaya_seeds")), false);
    }

    private RecipeItem inspectRecipe(String label, List<RecipeItem> ingredients, String plugin, String id) {
        if (ingredients == null) {
            output.sendMessage("[Bridge] " + label + ": 找不到对应配方");
            failed++;
            return null;
        }
        StringBuilder list = new StringBuilder();
        RecipeItem wanted = null;
        for (RecipeItem item : ingredients) {
            if (list.length() > 0) {
                list.append(", ");
            }
            if (item instanceof PluginItem pluginItem) {
                String token = pluginItem.getPlugin() + ":" + pluginItem.getItemId();
                list.append(token).append(" x").append(item.getAmount());
                if (plugin.equalsIgnoreCase(pluginItem.getPlugin())
                        && configuredIdContains(pluginItem, id)) {
                    wanted = item;
                }
                if ("craftengine".equalsIgnoreCase(pluginItem.getPlugin())) {
                    String[] alternatives = pluginItem.getItemId().split("\\|", -1);
                    for (int index = 1; index < alternatives.length; index++) {
                        String candidate = alternatives[index].trim();
                        if (candidate.toLowerCase(java.util.Locale.ROOT).startsWith("craftengine:")) {
                            output.sendMessage("[Bridge] 配置警告: " + label + " 的后续候选写了重复的"
                                    + " craftengine: 前缀（只有第一个 ID 需要）：" + candidate);
                            failed++;
                        }
                    }
                }
            } else {
                list.append(item.toConfigString());
            }
        }
        expect(label + " 已解析出 " + plugin + ":" + id, wanted != null, true);
        output.sendMessage("[Bridge] " + label + " 原料: " + list);
        return wanted;
    }

    /** BreweryX removes the plugin prefix only from the first ID before passing it to us. */
    private static boolean configuredIdContains(PluginItem item, String wanted) {
        if (item.getItemId() == null || wanted == null) {
            return false;
        }
        for (String candidate : item.getItemId().split("\\|", -1)) {
            if (candidate.trim().equalsIgnoreCase(wanted)) {
                return true;
            }
        }
        return false;
    }

    private static BCauldronRecipe findCauldron(String id) {
        for (BCauldronRecipe recipe : BCauldronRecipe.getConfigRecipes()) {
            if (id.equalsIgnoreCase(recipe.getId())) {
                return recipe;
            }
        }
        return null;
    }

    private static ItemStack craftEnginePaper(String id, String displayName) {
        ItemStack item = CraftEngineItemIds.withRawId(Material.PAPER, id);
        if (displayName != null) {
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(displayName);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack renamedCraftEngineItem(Material material, String id, String displayName) {
        ItemStack item = CraftEngineItemIds.withRawId(material, id);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(displayName);
        item.setItemMeta(meta);
        return item;
    }

    /** The shape previously (incorrectly) used to imitate a CraftEngine item. */
    private static ItemStack craftEnginePaperInPdc(String id) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(CraftEngineItemIds.PERSISTENT_KEY,
                org.bukkit.persistence.PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack craftEngineApple(String id) {
        return CraftEngineItemIds.withRawId(Material.APPLE, id);
    }

    private static ItemStack renamedApple(String name) {
        ItemStack item = new ItemStack(Material.APPLE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack renamedPaper(String name) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack playerHead(UUID ownerId, String ownerName) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        PlayerProfile profile = Bukkit.createProfile(ownerId, ownerName);
        meta.setPlayerProfile(profile);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack renamedHead(UUID ownerId, String ownerName, String displayName) {
        ItemStack item = playerHead(ownerId, ownerName);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setDisplayName(displayName);
        item.setItemMeta(meta);
        return item;
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static ItemStack potion(Material form, PotionType baseType, String displayName) {
        ItemStack item = new ItemStack(form);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setBasePotionType(baseType);
        if (displayName != null) {
            meta.setDisplayName(displayName);
        }
        item.setItemMeta(meta);
        return item;
    }

    private void expect(String label, boolean actual, boolean expected) {
        if (actual == expected) {
            passed++;
            output.sendMessage("[Bridge] 通过: " + label);
        } else {
            failed++;
            output.sendMessage("[Bridge] 失败: " + label + " (期望 " + expected + ", 实际 " + actual + ")");
        }
    }

    @Override
    public List<String> tabComplete(BreweryPlugin plugin, CommandSender sender, String alias, String[] args) {
        return List.of();
    }

    @Override
    public String permission() {
        return "brewery.admin";
    }

    @Override
    public boolean playerOnly() {
        return false;
    }
}
