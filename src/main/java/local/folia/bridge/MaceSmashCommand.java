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
 * Administrative grant/testing command:
 * /brewery macesmash &lt;player&gt; &lt;seconds&gt;
 */
final class MaceSmashCommand implements AddonCommand {
    static final String PERMISSION = "bridge.macesmash";
    private final MaceSmashManager manager;

    MaceSmashCommand(MaceSmashManager manager) {
        this.manager = manager;
    }

    @Override
    public void execute(BreweryPlugin plugin, Lang lang, CommandSender sender, String command, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("[Bridge] 用法: /brewery macesmash <玩家> <秒数>（1-180）");
            return;
        }
        if (!manager.isEnabled()) {
            sender.sendMessage("[Bridge] 活动酒命中特效当前已关闭（macesmash.yml 的 enabled: false）。");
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
            sender.sendMessage("[Bridge] 秒数必须是整数（1-180）。");
            return;
        }
        int granted = manager.grant(target, requested);
        sender.sendMessage("[Bridge] 已触发 " + target.getName() + " 的五号化合物重锤状态，窗口 "
                + granted + " 秒；期间合法近战按配置冷却触发音效与额外伤害。");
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
            for (String option : List.of("10", "30", "60", "120", "180")) {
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
