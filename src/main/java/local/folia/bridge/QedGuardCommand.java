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
 * Q.E.D. guard grant command:
 * /brewery qedguard &lt;player&gt; &lt;seconds&gt;
 */
final class QedGuardCommand implements AddonCommand {
    static final String PERMISSION = "bridge.qedguard";
    private final QedGuardManager manager;

    QedGuardCommand(QedGuardManager manager) {
        this.manager = manager;
    }

    @Override
    public void execute(BreweryPlugin plugin, Lang lang, CommandSender sender, String command, String[] args) {
        if (args.length != 3) {
            sender.sendMessage("[Bridge] 用法: /brewery qedguard <玩家> <秒数>（1-60）");
            return;
        }
        if (!manager.isEnabled()) {
            sender.sendMessage("[Bridge] Q.E.D. 守护当前已关闭。");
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
        if (granted == 0) {
            sender.sendMessage("[Bridge] Q.E.D. 守护未能授予。");
            return;
        }
        sender.sendMessage("[Bridge] 已给 " + target.getName() + " 授予 Q.E.D. 守护「不灭论证」，有效期 "
                + granted + " 秒；下一次致命伤害会被抵消并回满生命，重复授予只延长、不叠加次数。");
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
            for (String option : List.of("3", "6", "10", "60")) {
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
