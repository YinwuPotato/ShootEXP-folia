package moe.feo.shootexp;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;

/**
 * 玩家数据持久化管理器
 * 负责保存和加载玩家的 toggle 设置
 */
public class DataManager {

    private static final ShootEXP plugin = ShootEXP.getPlugin(ShootEXP.class);
    private static File dataFile;
    private static FileConfiguration dataConfig;
    private static boolean writable;
    private static boolean queued;
    private static final Object fileLock = new Object();

    /**
     * 初始化数据管理器
     */
    public static synchronized void init() {
        dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        dataConfig = new YamlConfiguration();
        queued = false;
        writable = false;
        try {
            java.nio.file.Files.createDirectories(dataFile.getParentFile().toPath());
            if (dataFile.exists()) dataConfig.load(dataFile);
            if (dataConfig.contains("players") && !dataConfig.isConfigurationSection("players")) {
                plugin.getLogger().severe("playerdata.yml 的 players 格式错误，已暂停写入以保护原文件。");
                return;
            }
            writable = true;
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException ex) {
            plugin.getLogger().log(Level.SEVERE, "玩家数据无法读取，已暂停写入以保护原文件", ex);
        }
    }

    /**
     * 保存所有玩家数据
     */
    public static void saveAllData() {
        synchronized (DataManager.class) {
            if (!writable) return;
            PlayerStatusManager.getAllStatuses().forEach(DataManager::update);
        }
        // 停服时一次写入所有玩家，并等待之前的后台保存结束。
        flush();
    }

    private static void update(UUID uuid, PlayerStatus status) {
        String path = "players." + uuid;
        dataConfig.set(path + ".receiveMessages", status.isReceivingMessages());
        dataConfig.set(path + ".canBeAttacked", status.attackPreference());
    }

    /**
     * 保存单个玩家数据
     * @param uuid 玩家UUID
     */
    public static synchronized void savePlayerData(UUID uuid) {
        PlayerStatus status = PlayerStatusManager.getStatus(uuid);
        if (status == null) return;
        update(uuid, status);
        if (writable && !queued) {
            queued = true;
            plugin.queueDataSave(DataManager::flush);
        }
    }

    private static void flush() {
        synchronized (fileLock) {
            String snapshot;
            synchronized (DataManager.class) {
                queued = false;
                if (!writable) return;
                snapshot = dataConfig.saveToString();
            }
            var target = dataFile.toPath();
            var temp = target.resolveSibling("playerdata.yml.tmp");
            try {
                java.nio.file.Files.writeString(temp, snapshot);
                try {
                    java.nio.file.Files.move(temp, target, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                    java.nio.file.Files.move(temp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                plugin.getLogger().log(Level.WARNING, "保存玩家数据失败", ex);
            }
        }
    }

    /**
     * 加载单个玩家数据
     * @param uuid 玩家UUID
     */
    public static synchronized void loadPlayerData(UUID uuid) {
        String path = "players." + uuid.toString();

        if (!dataConfig.contains(path)) {
            return; // 没有该玩家的数据，使用默认值
        }

        PlayerStatus status = PlayerStatusManager.getOrCreate(uuid);

        // 加载消息接收设置
        if (dataConfig.contains(path + ".receiveMessages")) {
            status.setReceiveMessages(dataConfig.getBoolean(path + ".receiveMessages"));
        }

        // 加载被攻击权限设置
        if (dataConfig.contains(path + ".canBeAttacked")) {
            status.setCanBeAttacked(dataConfig.getBoolean(path + ".canBeAttacked"));
        }
    }

    /**
     * 加载所有玩家数据
     */
    public static synchronized void loadAllData() {
        if (!dataConfig.isConfigurationSection("players")) {
            return; // 没有玩家数据
        }

        for (String key : dataConfig.getConfigurationSection("players").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                loadPlayerData(uuid);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().log(Level.WARNING, "无效的玩家UUID: " + key, e);
            }
        }
    }
}
