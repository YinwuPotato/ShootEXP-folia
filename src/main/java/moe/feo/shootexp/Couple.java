package moe.feo.shootexp;

import moe.feo.shootexp.config.Config;
import moe.feo.shootexp.config.Language;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Couple表示一对情侣
 * 包括一个进攻方和防守方
 */
public class Couple {

    private final Player attacker;// 进攻方
    private volatile Entity defender;// 防守方
    private final AtomicInteger numOfAttack = new AtomicInteger(0);// 攻击次数
    private final int period = 20;// 循环检查的间隔
    private ScheduledTask entityTask = null;// 定时任务对象
    private final AtomicBoolean isRunning = new AtomicBoolean(true);// 任务运行标志

    /**
     * 初始化一对情侣
     * @param attacker
     * 进攻方
     * @param defender
     * 防守方
     */
    public Couple(Player attacker, Entity defender) {
        this.attacker = attacker;
        this.defender = defender;
        // 创建定时检查任务
        Runnable timerRunnable = createTimerRunnable();
        entityTask = (ScheduledTask) FoliaScheduler.runAtEntityFixedRate(attacker, ShootEXP.getPlugin(ShootEXP.class), timerRunnable, 1, period);
    }

    /**
     * 创建定时检查的Runnable
     */
    private Runnable createTimerRunnable() {
        return new Runnable() {
            private int cacheNumOfAttack = 0;// 缓存的攻击次数
            private int attackTimeoutCount = 0;// 攻击超时计数

            @Override
            public void run() {
                if (!isRunning.get()) {
                    return;
                }
                checkNum();
                checkTimes();
            }

            /**
             * 检查玩家是否超时
             */
            public void checkTimes() {
                int current = numOfAttack.get();
                if (current > cacheNumOfAttack) {
                    attackTimeoutCount = 0;
                } else {
                    attackTimeoutCount++;
                }
                int timeoutCount = Math.max(1, Config.ATTACK_TIMEOUT.getInt() / period);
                if (attackTimeoutCount > timeoutCount) {// 超时
                    stopTimer();
                    CoupleManager.removeCouple(attacker.getUniqueId());// 从干活玩家名单中删除
                }
                cacheNumOfAttack = numOfAttack.get();
            }

            /**
             * 检查攻击次数
             */
            public void checkNum() {
                // Folia R6：防守者可能已移动到其他区域；仅在本区域线程内读取其状态
                if (defender == null || !Bukkit.isOwnedByCurrentRegion(defender)) {
                    stopTimer();
                    CoupleManager.removeCouple(attacker.getUniqueId());
                    return;
                }
                // 检查防守者是否有效
                if (!defender.isValid()) {
                    stopTimer();
                    CoupleManager.removeCouple(attacker.getUniqueId());
                    return;
                }

                if (defender instanceof Player target) {
                    PlayerStatus targetStatus = PlayerStatusManager.getStatus(target.getUniqueId());
                    if (targetStatus != null && !targetStatus.canBeAttacked()) {
                        stopTimer();
                        CoupleManager.removeCouple(attacker.getUniqueId());
                        return;
                    }
                }
                PlayerStatus status = PlayerStatusManager.getOrCreate(attacker.getUniqueId());
                if (numOfAttack.get() >= status.getRequiredAttackTimes()) {
                    int EXPAmount = status.ejaculation();
                    boolean isTranslate = false;
                    String msg;
                    String sound;
                    if (EXPAmount != 0) {
                        // 施法对象显示名：玩家→玩家名；命名牌→自定义名；无命名牌→可翻译实体 key（客户端显示中文）
                        String recipientDisplay;
                        if (defender instanceof Player) {
                            recipientDisplay = defender.getName();
                        } else {
                            recipientDisplay = defender.getCustomName() != null
                                ? defender.getCustomName()
                                : "entity.minecraft." + defender.getType().name().toLowerCase();
                        }
                        ItemStack EXPItem = new EXP(attacker.getName(), recipientDisplay, EXPAmount).getEXPItem();
                        // 防守者线程掉物
                        final Entity capturedDefender = defender;
                        FoliaScheduler.runAtEntity(capturedDefender, () -> {
                            org.bukkit.entity.Item itemEntity = capturedDefender.getWorld().dropItem(capturedDefender.getLocation(), EXPItem);
                            itemEntity.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
                        });
                        msg = Language.MESSAGES_SHOOT.getString().replace("%ATTACKER%", attacker.getName())
                                .replace("%TIMES%", String.valueOf(numOfAttack.get())).replace("%AMOUNT%", String.valueOf(EXPAmount));
                        sound = Config.SOUND_SHOOT.getString();
                    } else {
                        msg = Language.MESSAGES_SHOOT_NO_EXP.getString().replace("%ATTACKER%", attacker.getName())
                                .replace("%TIMES%", String.valueOf(numOfAttack.get()));
                        sound = Config.SOUND_SHOOT_NO_EXP.getString();
                    }
                    if (defender instanceof Player) {
                        msg = msg.replace("%DEFENDER%", defender.getName());
                    } else {
                        String defenderName = defender.getCustomName();
                        // 没有自定义名称，显示可翻译字符串名称
                        if (defenderName == null) {
                            isTranslate = true;
                        } else {// 有自定义名称，显示自定义名称
                            msg = msg.replace("%DEFENDER%", defender.getCustomName());
                        }
                    }
                    // 创建 final 副本用于 lambda 表达式
                    final String finalMsg = msg;
                    final String finalSound = sound;
                    Component message;
                    if (isTranslate) {
                        String path = "entity.minecraft." + defender.getType().name().toLowerCase(java.util.Locale.ROOT);
                        message = Util.translateEntityComponent(finalMsg, "%DEFENDER%", path);
                    } else {
                        message = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                                .legacySection().deserialize(finalMsg);
                    }
                    PlayerStatusManager.deliver(message, Config.PRIVATE_MESSAGE.getBoolean(),
                            attacker, defender instanceof Player player ? player : null);
                    // 在攻击者所在区域线程播放声音
                    FoliaScheduler.runAtEntity(attacker, () -> {
                        attacker.getWorld().playSound(attacker.getLocation(), finalSound, SoundCategory.PLAYERS, 1, 1);
                    });
                    stopTimer();// 将定时器移除
                    CoupleManager.removeCouple(attacker.getUniqueId());// 把这个对象从正在干活的列表中移除
                }
            }
        };
    }

    /**
     * 停止定时器
     */
    private void stopTimer() {
        isRunning.set(false);
        if (entityTask != null) {
            entityTask.cancel();
            entityTask = null;
        }
    }

    /**
     * 停止此情侣的定时任务并清理
     */
    public void stop() {
        stopTimer();
    }

    /**
     * 设置防守方
     * @param defender
     * 防守方
     */
    public void setDefender(Entity defender) {
        this.defender = defender;
    }

    /**
     * 攻击一次
     */
    public void attack() {
        numOfAttack.incrementAndGet();
    }
}
