package moe.feo.shootexp;

import org.bukkit.entity.Player;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 这个类维护了一个玩家状态的map
 */
public class PlayerStatusManager {

    private static final Map<UUID, PlayerStatus> statusMap = new ConcurrentHashMap<>();

    /**
     * 添加一个玩家状态
     * @param uuid
     * 玩家的UUID
     * @param status
     * 玩家的状态
     */
    public static void addStatus(UUID uuid, PlayerStatus status) {
        statusMap.put(uuid, status);
    }

    /** 判断指定的uuid的玩家是否有状态
     * @param uuid
     * 玩家的UUID
     * @return 玩家是否存在状态
     */
    public static boolean hasStatus(UUID uuid) {
        return statusMap.containsKey(uuid);
    }

    /**
     * 获取指定的uuid的玩家的状态
     * @param uuid
     * 玩家的UUID
     * @return 玩家的状态
     */

    public static PlayerStatus getStatus(UUID uuid) {
        return statusMap.get(uuid);
    }
    static PlayerStatus getOrCreate(UUID uuid) {
        return statusMap.computeIfAbsent(uuid, key -> new PlayerStatus());
    }

    /** 广播与私聊统一按接收者的设置投递，且在同一消息内去重。 */
    static void deliver(Component message, boolean privateMode, Player... recipients) {
        if (!privateMode) {
            Bukkit.getOnlinePlayers().forEach(player -> send(player, message));
            return;
        }
        var seen = new java.util.HashSet<UUID>();
        for (Player player : recipients) {
            if (player != null && seen.add(player.getUniqueId())) send(player, message);
        }
    }

    private static void send(Player player, Component message) {
        FoliaScheduler.runAtEntity(player, () -> {
            PlayerStatus status = getStatus(player.getUniqueId());
            if (player.isOnline() && (status == null || status.isReceivingMessages())) player.sendMessage(message);
        });
    }


    /**
     * 移除一个玩家状态（玩家退出时调用，防止离线条目永久驻留）
     * @param uuid
     * 玩家的UUID
     */
    public static void remove(UUID uuid) {
        PlayerStatus removed = statusMap.remove(uuid);
        if (removed != null) removed.stopRestores();
    }

    /**
     * 获取所有玩家状态
     * @return 所有玩家状态的 Map
     */
    public static Map<UUID, PlayerStatus> getAllStatuses() {
        return statusMap;
    }

    /**
     * 清空所有玩家状态
     */
    public static void clear() {
        statusMap.values().forEach(PlayerStatus::stopRestores);
        statusMap.clear();
    }
}
