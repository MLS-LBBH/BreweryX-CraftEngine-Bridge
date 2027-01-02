package local.folia.bridge;

import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.addons.AddonCommand;
import com.dre.brewery.configuration.files.Lang;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Q.E.D. reward helper for servers whose command dispatcher does not register
 * the vanilla {@code team} and {@code tag} commands.
 *
 * <p>Recipe/server command usage:
 * {@code breweryx qedreward <player>}. The first call gives the Q.E.D. paper
 * certificate and records it with a persistent scoreboard tag. Every call
 * ensures that the player belongs to the gold-prefixed solver team. Later calls
 * never give another certificate.</p>
 *
 * <p>Administrative diagnostics: {@code status <player>} and {@code reset <player>}.</p>
 */
final class QedRewardCommand implements AddonCommand {
    static final String PERMISSION = "bridge.qedreward";
    static final String TEAM_NAME = "solvers";
    static final String SOLVER_TAG = "qed_solver";

    private static final Component PREFIX = Component.text("[解出者] ")
            .color(NamedTextColor.GOLD)
            .decorate(TextDecoration.BOLD);
    private static final Component PAPER_NAME = Component.text("Q.E.D.")
            .color(NamedTextColor.GOLD)
            .decorate(TextDecoration.BOLD);
    private static final Component PAPER_LORE = Component.text("答案不是终点，提问才是。")
            .color(TextColor.color(0x9D3BFF))
            .decorate(TextDecoration.ITALIC);

    @Override
    public void execute(BreweryPlugin plugin, Lang lang, CommandSender sender, String command, String[] args) {
        if (args.length == 2 && !isAdminVerb(args[1])) {
            grant(plugin, sender, args[1]);
            return;
        }
        if (args.length == 3 && "status".equalsIgnoreCase(args[1])) {
            status(sender, args[2]);
            return;
        }
        if (args.length == 3 && "reset".equalsIgnoreCase(args[1])) {
            reset(plugin, sender, args[2]);
            return;
        }
        sender.sendMessage("[Bridge] 用法: /brewery qedreward <玩家> | status <玩家> | reset <玩家>");
    }

    static boolean isAdminVerb(String value) {
        return "status".equalsIgnoreCase(value) || "reset".equalsIgnoreCase(value);
    }

    private static void grant(BreweryPlugin plugin, CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            sender.sendMessage("[Bridge] Q.E.D. 奖励未发放：未找到在线玩家 " + playerName);
            return;
        }
        Scoreboard board = mainScoreboard();
        if (board == null) {
            sender.sendMessage("[Bridge] Q.E.D. 奖励未发放：当前没有可用计分板。");
            return;
        }

        Team team = board.getTeam(TEAM_NAME);
        if (team == null) {
            try {
                team = createTeam(board);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                plugin.getLogger().log(Level.SEVERE,
                        "[Bridge] Q.E.D. reward: could not create scoreboard team " + TEAM_NAME, ex);
                sender.sendMessage("[Bridge] Q.E.D. 奖励未发放：无法创建 [解出者] 队伍。");
                return;
            }
            if (team == null) {
                plugin.getLogger().severe("[Bridge] Q.E.D. reward: team creation returned no team " + TEAM_NAME);
                sender.sendMessage("[Bridge] Q.E.D. 奖励未发放：无法取得 [解出者] 队伍。");
                return;
            }
        }
        team.color(NamedTextColor.GOLD);
        team.prefix(PREFIX);
        Team previous = board.getEntryTeam(target.getName());
        if (previous != null && !previous.equals(team)) {
            previous.removeEntry(target.getName());
        }
        if (!team.equals(previous)) {
            team.addEntry(target.getName());
        }

        boolean alreadyRewarded = target.getScoreboardTags().contains(SOLVER_TAG);
        if (alreadyRewarded) {
            plugin.getLogger().info("[Bridge] Q.E.D. reward: player=" + target.getName()
                    + ", team=" + TEAM_NAME + ", first_time=false, paper_given=false");
            sender.sendMessage("[Bridge] " + target.getName() + " 已加入 [解出者] 前缀队伍；"
                    + "此前已领取过 Q.E.D. 纪念纸，本次不重复发放。");
            return;
        }

        ItemStack certificate = createCertificate();
        Map<Integer, ItemStack> overflow = target.getInventory().addItem(certificate);
        for (ItemStack remainder : overflow.values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), remainder);
        }
        target.addScoreboardTag(SOLVER_TAG);
        plugin.getLogger().info("[Bridge] Q.E.D. reward: player=" + target.getName()
                + ", team=" + TEAM_NAME + ", first_time=true, paper_given=true"
                + (overflow.isEmpty() ? "" : ", paper_dropped=true"));
        sender.sendMessage("[Bridge] " + target.getName() + " 已加入 [解出者] 前缀队伍，"
                + "并领取首次 Q.E.D. 纪念纸。");
    }

    private static void status(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            sender.sendMessage("[Bridge] 未找到在线玩家: " + playerName);
            return;
        }
        Scoreboard board = mainScoreboard();
        Team team = board == null ? null : board.getEntryTeam(target.getName());
        int certificates = 0;
        for (ItemStack item : target.getInventory().getContents()) {
            if (isCertificate(item)) {
                certificates++;
            }
        }
        sender.sendMessage("[Bridge] Q.E.D. 状态 " + target.getName()
                + ": team=" + (team == null ? "none" : team.getName())
                + ", tag=" + target.getScoreboardTags().contains(SOLVER_TAG)
                + ", certificates=" + certificates);
    }

    private static void reset(BreweryPlugin plugin, CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            sender.sendMessage("[Bridge] 未找到在线玩家: " + playerName);
            return;
        }
        Scoreboard board = mainScoreboard();
        if (board != null) {
            Team team = board.getEntryTeam(target.getName());
            if (team != null && TEAM_NAME.equals(team.getName())) {
                team.removeEntry(target.getName());
            }
        }
        target.removeScoreboardTag(SOLVER_TAG);
        int removed = 0;
        ItemStack[] contents = target.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (isCertificate(contents[slot])) {
                target.getInventory().setItem(slot, null);
                removed++;
            }
        }
        plugin.getLogger().info("[Bridge] Q.E.D. reward reset: player=" + target.getName()
                + ", team_removed=" + TEAM_NAME + ", tag_removed=" + SOLVER_TAG
                + ", certificates_removed=" + removed);
        sender.sendMessage("[Bridge] 已清除 " + target.getName()
                + " 的 Q.E.D. 测试状态：队伍成员、首次标记、纪念纸 " + removed + " 张。");
    }

    private static Scoreboard mainScoreboard() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        return manager == null ? null : manager.getMainScoreboard();
    }

    /**
     * Folia's CraftScoreboard rejects {@code registerNewTeam}, while the
     * underlying server scoreboard still supports creating a team. Create it
     * through that handle, then use the ordinary Bukkit Team wrapper.
     */
    private static Team createTeam(Scoreboard board) throws ReflectiveOperationException {
        Method getHandle = board.getClass().getMethod("getHandle");
        Object handle = getHandle.invoke(board);
        Method addTeam = handle.getClass().getMethod("addPlayerTeam", String.class);
        addTeam.invoke(handle, TEAM_NAME);
        return board.getTeam(TEAM_NAME);
    }

    private static ItemStack createCertificate() {
        ItemStack paper = new ItemStack(Material.PAPER);
        ItemMeta meta = paper.getItemMeta();
        meta.displayName(PAPER_NAME);
        meta.lore(List.of(PAPER_LORE));
        meta.setEnchantmentGlintOverride(true);
        paper.setItemMeta(meta);
        return paper;
    }

    private static boolean isCertificate(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName()
                && PAPER_NAME.equals(meta.displayName());
    }

    @Override
    public List<String> tabComplete(BreweryPlugin plugin, CommandSender sender, String label, String[] args) {
        if (args.length == 2) {
            String prefix = args[1].toLowerCase(java.util.Locale.ROOT);
            List<String> names = new java.util.ArrayList<>();
            for (String option : List.of("status", "reset")) {
                if (option.startsWith(prefix)) {
                    names.add(option);
                }
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(java.util.Locale.ROOT).startsWith(prefix)) {
                    names.add(player.getName());
                }
            }
            return names;
        }
        if (args.length == 3) {
            String prefix = args[2].toLowerCase(java.util.Locale.ROOT);
            List<String> names = new java.util.ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(java.util.Locale.ROOT).startsWith(prefix)) {
                    names.add(player.getName());
                }
            }
            return names;
        }
        return List.of();
    }

    @Override
    public String permission() {
        return PERMISSION;
    }

    @Override
    public boolean playerOnly() {
        return false;
    }
}
