package local.folia.bridge;

import com.dre.brewery.BreweryPlugin;
import com.dre.brewery.api.addons.AddonCommand;
import com.dre.brewery.configuration.files.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Administrative grant command:
 * /brewery onehitkill &lt;player&gt; &lt;seconds&gt;
 */
final class OneHitKillCommand implements AddonCommand {
    static final String PERMISSION = "bridge.onehitkill";
    private final OneHitKillManager manager;

    OneHitKillCommand(OneHitKillManager manager) {
        this.manager = manager;
    }

    @Override
    public void execute(BreweryPlugin plugin, Lang lang, CommandSender sender, String command, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("[Bridge] 用法: /brewery onehitkill <玩家> <秒数>（1-60）");
            return;
        }
        if (!manager.isEnabled()) {
            sender.sendMessage(BridgeBuildProfile.ONE_HIT_KILL_LOCKED_OFF
                    ? "[Bridge] 土豆特供版已将单次秒杀固定关闭；请使用 BreweryX 核心原生实现。"
                    : "[Bridge] 单次秒杀功能当前已关闭（onehitkill.yml 的 enabled: false）。");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("[Bridge] 未找到在线玩家: " + args[1]);
            return;
        }
        int requested;
        try {
            requested = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            sender.sendMessage("[Bridge] 秒数必须是整数（1-60）。");
            return;
        }
        int granted = manager.grant(target, requested);
        sender.sendMessage("[Bridge] 已给 " + target.getName() + " 授予单次秒杀状态，有效期 "
                + granted + " 秒；仅对下一次合法近战普攻生效，重复授予不叠加次数。");
    }

    @Override
    public List<String> tabComplete(BreweryPlugin plugin, CommandSender sender, String label, String[] args) {
        if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    names.add(player.getName());
                }
            }
            return names;
        }
        if (args.length == 3) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            List<String> seconds = new ArrayList<>();
            for (String option : List.of("3", "4", "5", "60")) {
                if (option.startsWith(prefix)) {
                    seconds.add(option);
                }
            }
            return seconds;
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
