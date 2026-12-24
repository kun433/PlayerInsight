package com.playerinsight;

import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * 版本适配层（Paper 26.3 / 26.4.1 通用版：按 26.3 API 编译，api-version 26.3，26.4.1 向后兼容）。
 *
 * <p>各版本插件的其余源码完全一致，只有这里保存版本差异：
 * 方块状态串、延迟/客户端品牌、服务器原生统计、游泳/激流等新版本独有能力。
 */
public final class Compat {

    public static final String MINECRAFT_VERSION = detectMinecraftVersion();
    public static final String PLATFORM_NOTE = "适用于 Paper 26.3 / 26.4.1（Java 25 字节码）";

    /** 运行时取服务端版本（26.3 返回 26.3，26.4.1 返回 26.4.1）；离线测试无服务端时回落到 26.3+。 */
    private static String detectMinecraftVersion() {
        try {
            String v = org.bukkit.Bukkit.getMinecraftVersion();
            if (v != null && !v.isEmpty()) {
                return v;
            }
        } catch (Throwable ignored) {
        }
        return "26.3+";
    }

    private Compat() {
    }

    /** 方块状态串；1.13+ 使用方块状态（如 facing=north / age=7）。 */
    public static String blockState(Block block) {
        try {
            return block.getBlockData().getAsString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static int ping(Player player) {
        try {
            return player.getPing();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String clientBrand(Player player) {
        try {
            String brand = player.getClientBrandName();
            return brand == null ? "" : brand;
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean isSwimming(Player player) {
        try {
            return player.isSwimming();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isRiptiding(Player player) {
        try {
            return player.isRiptiding();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 睡觉结果（例如 OK / NOT_POSSIBLE_HERE / NOT_POSSIBLE_NOW）。 */
    public static String bedResult(org.bukkit.event.player.PlayerBedEnterEvent event) {
        try {
            return event.getBedEnterResult().name();
        } catch (Throwable t) {
            return "";
        }
    }

    /** 1.21 的统计名是 PLAY_ONE_MINUTE，单位仍然是 tick。 */
    public static long playtimeTicks(Player player) {
        try {
            return player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        } catch (Throwable t) {
            return 0L;
        }
    }

    /** 物品的命名空间 ID（1.21 用 Material 的 Key，如 minecraft:diamond_sword）。 */
    public static String itemId(org.bukkit.inventory.ItemStack stack) {
        try {
            if (stack == null || stack.getType() == Material.AIR) {
                return "";
            }
            return stack.getType().getKey().toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /** 服务器 1 分钟平均 TPS；拿不到返回 -1。 */
    public static double tps() {
        try {
            double[] tps = org.bukkit.Bukkit.getServer().getTPS();
            return tps != null && tps.length > 0 ? tps[0] : -1.0;
        } catch (Throwable t) {
            return -1.0;
        }
    }

    /** 真人玩家（非 NPC / 假人）。 */
    public static boolean isRealPlayer(Player player) {
        try {
            return player.getAddress() != null;
        } catch (Throwable t) {
            return true;
        }
    }

    /** 方块被破坏后的掉落物清单（形如 "DIAMOND x1, STONE x1"）。 */
    public static String dropList(Block block, org.bukkit.inventory.ItemStack tool) {
        try {
            java.util.Collection<org.bukkit.inventory.ItemStack> drops =
                    tool == null ? block.getDrops() : block.getDrops(tool);
            StringBuilder b = new StringBuilder();
            int shown = 0;
            for (org.bukkit.inventory.ItemStack drop : drops) {
                if (drop == null || drop.getType() == Material.AIR) {
                    continue;
                }
                if (b.length() > 0) {
                    b.append(", ");
                }
                b.append(drop.getType().name()).append(" x").append(drop.getAmount());
                if (++shown >= 8) {
                    break;
                }
            }
            return b.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /** 走传送门的传送原因（下界门 / 末地门 / 末地折跃门）。 */
    public static boolean isPortalCause(org.bukkit.event.player.PlayerTeleportEvent.TeleportCause cause) {
        return cause == org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                || cause == org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.END_PORTAL
                || cause == org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.END_GATEWAY;
    }

    /**
     * 服务器原生累计统计快照（历史总量，不受本月范围限制）。
     * 取自 Minecraft 自己的统计系统，用于和本插件记录的数据对照。
     */
    public static Map<String, Integer> lifetimeSnapshot(Player player) {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<String, Integer>();
        put(out, "累计死亡", player, Statistic.DEATHS);
        put(out, "累计击杀玩家", player, Statistic.PLAYER_KILLS);
        put(out, "累计击杀怪物", player, Statistic.MOB_KILLS);
        put(out, "累计钓鱼", player, Statistic.FISH_CAUGHT);
        put(out, "累计繁殖动物", player, Statistic.ANIMALS_BRED);
        put(out, "累计附魔物品", player, Statistic.ITEM_ENCHANTED);
        put(out, "累计与村民交易", player, Statistic.TRADED_WITH_VILLAGER);
        put(out, "累计与村民交谈", player, Statistic.TALKED_TO_VILLAGER);
        put(out, "累计睡觉", player, Statistic.SLEEP_IN_BED);
        put(out, "累计跳跃", player, Statistic.JUMP);
        putTenths(out, "累计造成伤害(点)", player, Statistic.DAMAGE_DEALT);
        putTenths(out, "累计承受伤害(点)", player, Statistic.DAMAGE_TAKEN);
        put(out, "累计拾取物品", player, Statistic.PICKUP);
        put(out, "累计丢弃物品", player, Statistic.DROP);
        putCm(out, "累计步行", player, Statistic.WALK_ONE_CM);
        putCm(out, "累计疾跑", player, Statistic.SPRINT_ONE_CM);
        putCm(out, "累计游泳", player, Statistic.SWIM_ONE_CM);
        putCm(out, "累计飞行", player, Statistic.FLY_ONE_CM);
        putCm(out, "累计鞘翅飞行", player, Statistic.AVIATE_ONE_CM);
        putCm(out, "累计坐船", player, Statistic.BOAT_ONE_CM);
        putCm(out, "累计坐矿车", player, Statistic.MINECART_ONE_CM);
        putCm(out, "累计骑马", player, Statistic.HORSE_ONE_CM);
        putCm(out, "累计骑猪", player, Statistic.PIG_ONE_CM);
        putMined(out, "累计挖到", player, Material.DIAMOND_ORE);
        putMined(out, "累计挖到", player, Material.DEEPSLATE_DIAMOND_ORE);
        putMined(out, "累计挖到", player, Material.ANCIENT_DEBRIS);
        putMined(out, "累计挖到", player, Material.GOLD_ORE);
        putMined(out, "累计挖到", player, Material.IRON_ORE);
        putMined(out, "累计挖到", player, Material.COAL_ORE);
        putMined(out, "累计挖到", player, Material.REDSTONE_ORE);
        putMined(out, "累计挖到", player, Material.LAPIS_ORE);
        putMined(out, "累计挖到", player, Material.EMERALD_ORE);
        putMined(out, "累计挖到", player, Material.COPPER_ORE);
        putMined(out, "累计挖到", player, Material.NETHER_QUARTZ_ORE);
        putMined(out, "累计挖到", player, Material.OBSIDIAN);
        putMined(out, "累计挖到", player, Material.STONE);
        putMined(out, "累计挖到", player, Material.DEEPSLATE);
        putMined(out, "累计挖到", player, Material.OAK_LOG);
        putMined(out, "累计挖到", player, Material.SAND);
        putMined(out, "累计挖到", player, Material.GRAVEL);
        return out;
    }

    private static void put(Map<String, Integer> out, String label, Player player, Statistic stat) {
        try {
            out.put(label, Integer.valueOf(player.getStatistic(stat)));
        } catch (Throwable ignored) {
            // 该统计项在此版本不存在
        }
    }

    private static void putCm(Map<String, Integer> out, String label, Player player, Statistic stat) {
        try {
            int cm = player.getStatistic(stat);
            out.put(label + "(格)", Integer.valueOf(cm / 100));
        } catch (Throwable ignored) {
            // 忽略
        }
    }

    /** 伤害类统计的单位是 0.1 点，换算成点数。 */
    private static void putTenths(Map<String, Integer> out, String label, Player player, Statistic stat) {
        try {
            int raw = player.getStatistic(stat);
            out.put(label, Integer.valueOf(raw / 10));
        } catch (Throwable ignored) {
            // 忽略
        }
    }

    private static void putMined(Map<String, Integer> out, String prefix, Player player, Material material) {
        try {
            int value = player.getStatistic(Statistic.MINE_BLOCK, material);
            if (value > 0) {
                out.put(prefix + " " + material.name(), Integer.valueOf(value));
            }
        } catch (Throwable ignored) {
            // 忽略
        }
    }
}
