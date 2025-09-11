package com.github.azuazu3939.mythiclogger;

import javassist.*;
import net.blueberrymc.nativeutil.ClassDefinition;
import net.blueberrymc.nativeutil.NativeUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;

@SuppressWarnings("SameParameterValue")
public final class MythicLogger extends JavaPlugin implements CommandExecutor {

    private static final ClassPool cp = ClassPool.getDefault();

    @Override
    public void onEnable() {
        Objects.requireNonNull(getCommand("mythiclogger")).setExecutor(this);
        reload();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String[] args) {
        reload();
        sender.sendMessage(Component.text("§aMythicLoggerはリロードされました。"));
        return true;
    }

    private void queueClass(String name, Function<String, byte[]> bytecodeProvider) {
        Class<?> clazz = getLoadedClass(name);
        if (clazz != null) {
            getLogger().info(name + " is already loaded, attempting to redefine the class");
            byte[] bytecode = bytecodeProvider.apply(name);
            NativeUtil.redefineClasses(new ClassDefinition[]{new ClassDefinition(clazz, bytecode)});
            getLogger().info(name + " has been redefined");
        } else {
            getLogger().info(name + " is not loaded, registering a class load hook");
            NativeUtil.registerClassLoadHook((classLoader, cname, redefiningClass, protectionDomain, bytes) -> {
                if (cname.replace('/', '.').equals(name)) {
                    getLogger().info("Modifying class " + name);
                    byte[] bytecode = bytecodeProvider.apply(name);
                    getLogger().info("Modified class " + name);
                    return bytecode;
                }
                return null;
            });
        }
    }

    private static byte[] rewriteMythicLoggerClass(String name) {
        try {
            cp.appendClassPath(new LoaderClassPath(Class.forName("io.lumine.mythic.bukkit.MythicBukkit").getClassLoader()));
            cp.appendClassPath(new LoaderClassPath(MythicLogger.class.getClassLoader()));
            CtClass cc = cp.get(name);
            cc.defrost();

            String rewrite1 = "com.github.azuazu3939.mythiclogger.MythicLogger.sendMessage($1);";
            String rewrite2 = "com.github.azuazu3939.mythiclogger.MythicLogger.sendMessage($2);";

            cc.getDeclaredMethod("log",
                    new CtClass[]{
                            cp.get("java.lang.String")
            }).insertAfter(rewrite1);

            cc.getDeclaredMethod("log",
                    new CtClass[]{
                            cp.get("java.lang.String"),
                            cp.get("java.lang.Object[]")
            }).insertAfter(rewrite1);

            cc.getDeclaredMethod("log",
                    new CtClass[]{
                            cp.get("java.util.logging.Level"),
                            cp.get("java.lang.String")
            }).insertAfter(rewrite2);

            cc.getDeclaredMethod("log",
                    new CtClass[]{
                            cp.get("java.util.logging.Level"),
                            cp.get("java.lang.String"),
                            cp.get("java.lang.Object[]")
            }).insertAfter(rewrite2);

            return cc.toBytecode();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static @Nullable Class<?> getLoadedClass(String className) {
        for (Class<?> clazz : NativeUtil.getLoadedClasses()) {
            if (clazz.getTypeName().equals(className)) {
                return clazz;
            }
        }
        return null;
    }

    public void reload() {
        reloadConfig();
        queueClass("io.lumine.mythic.core.logging.MythicLogger", MythicLogger::rewriteMythicLoggerClass);
    }

    private static final Map<String, String> ansiToMinecraft = Map.ofEntries(
            Map.entry("\u001b[30m", "§0"),
            Map.entry("\u001b[31m", "§c"),
            Map.entry("\u001b[32m", "§a"),
            Map.entry("\u001b[33m", "§e"),
            Map.entry("\u001b[34m", "§9"),
            Map.entry("\u001b[35m", "§5"),
            Map.entry("\u001b[36m", "§b"),
            Map.entry("\u001b[37m", "§f"),
            Map.entry("\u001b[0m",  "§r"),
            Map.entry("\u001b[1m",  "§l"),
            Map.entry("\u001b[2m",  "§o"),
            Map.entry("\u001b[4m",  "§n")
    );

    private static String convert(String input) {
        for (Map.Entry<String, String> entry : ansiToMinecraft.entrySet()) {
            input = input.replace(entry.getKey(), entry.getValue());
        }
        return input;
    }

    public static void sendMessage(String message) {
        Bukkit.getOnlinePlayers().forEach(player -> {
            if (!player.hasPermission("mythiclogger.command.mythiclogger")) return;
            player.sendMessage(Component.text(convert(message)));
        });
    }
}
