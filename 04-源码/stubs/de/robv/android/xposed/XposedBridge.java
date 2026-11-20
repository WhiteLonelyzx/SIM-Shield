package de.robv.android.xposed;

import java.util.Set;

/**
 * Xposed API 桩 —— 仅用于编译，绝不进 dex（只作为 classpath）。
 * 签名必须与真实 XposedBridge 完全一致，否则运行时会 NoSuchMethodError。
 */
public final class XposedBridge {
    public static void log(String text) { }
    public static void log(Throwable t) { }
    public static Set<XC_MethodHook.Unhook> hookAllMethods(
            Class<?> hookClass, String methodName, XC_MethodHook callback) { return null; }
    public static Set<XC_MethodHook.Unhook> hookAllConstructors(
            Class<?> hookClass, XC_MethodHook callback) { return null; }
}
