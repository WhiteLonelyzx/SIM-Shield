package com.lonix.simshield;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Collections;

/**
 * SIM Shield —— 只在 TikTok 进程里生效，其它应用一律不碰。
 *
 * 三层保险（对应「误伤国内应用」的担心）：
 *   1. LSPosed 作用域（用户选）—— 第一层
 *   2. 代码内硬白名单 ALLOW —— 就算作用域勾错，也只对 TikTok 生效
 *   3. /data/adb/simshield/mode 写 off —— 一键停用，不用卸载
 *
 * 模式（缺省 kr）：
 *   kr    伪造成韩国 SK Telecom 45005（推荐：插卡用流量时前后一致）
 *   hide  让 App 认为没有 SIM 卡（等同拔卡）
 *   off   完全不 hook
 * 额外开关：mode 里再写 props 才 hook android.os.SystemProperties（默认不开）
 */
public class Hook implements IXposedHookLoadPackage {

    /** 只允许这些包；TikTok 全系，抖音(aweme)故意不在内 */
    private static final String[] ALLOW = {
            "com.zhiliaoapp.musically",     // TikTok（Google Play 版）
            "com.ss.android.ugc.trill",     // TikTok（部分地区）
            "com.zhiliaoapp.musically.go"   // TikTok Lite
    };

    private static final String DIR = "/data/adb/simshield";
    private static final String MODE_FILE = DIR + "/mode";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) throws Throwable {
        if (lp == null || lp.classLoader == null || lp.packageName == null) return;

        if (!allowed(lp.packageName)) return;   // 白名单外：静默退出，不写日志

        String mode = readMode();
        if ("off".equals(mode)) {
            XposedBridge.log("[SIMShield] disabled by mode=off (" + lp.packageName + ")");
            return;
        }
        boolean hide = "hide".equals(mode);
        boolean props = mode.contains("props");

        String simIso   = hide ? "" : "kr";
        String simOp    = hide ? "" : "45005";
        String simName  = hide ? "" : "SK Telecom";
        int    simState = hide ? 1 /*ABSENT*/ : 5 /*READY*/;
        boolean hasIcc  = !hide;

        Class<?> tm = safeClass(lp, "android.telephony.TelephonyManager");
        if (tm != null) {
            hook(tm, "getSimState", simState);
            hook(tm, "getSimState", simState, int.class);
            hook(tm, "getSimOperator", simOp);
            hook(tm, "getSimOperator", simOp, int.class);
            hook(tm, "getSimOperatorName", simName);
            hook(tm, "getSimOperatorName", simName, int.class);
            hook(tm, "getSimCountryIso", simIso);
            hook(tm, "getSimCountryIso", simIso, int.class);
            hook(tm, "getNetworkCountryIso", simIso);
            hook(tm, "getNetworkCountryIso", simIso, int.class);
            hook(tm, "getNetworkOperator", simOp);
            hook(tm, "getNetworkOperator", simOp, int.class);
            hook(tm, "getNetworkOperatorName", simName);
            hook(tm, "getNetworkOperatorName", simName, int.class);
            hook(tm, "hasIccCard", hasIcc);
            hook(tm, "hasIccCard", hasIcc, int.class);
            hook(tm, "getSimSerialNumber", "");
            hook(tm, "getSimSerialNumber", "", int.class);
            hook(tm, "getSubscriberId", "");
            hook(tm, "getSubscriberId", "", int.class);
            hook(tm, "getLine1Number", "");
            hook(tm, "getLine1Number", "", int.class);
            hook(tm, "isNetworkRoaming", Boolean.FALSE);
        }

        Class<?> sm = safeClass(lp, "android.telephony.SubscriptionManager");
        if (sm != null) {
            hook(sm, "getActiveSubscriptionInfoList", Collections.emptyList());
            hook(sm, "getActiveSubscriptionInfoList", Collections.emptyList(), int.class);
            hook(sm, "getActiveSubscriptionInfoCount", 0);
            hook(sm, "getActiveSubscriptionInfo", null);
            hook(sm, "getActiveSubscriptionInfoForSimSlotIndex", null);
            hook(sm, "getActiveSubscriptionInfoForSimSlotIndex", null, int.class);
        }

        if (props) hookSystemProperties(lp, hide);

        XposedBridge.log("[SIMShield] loaded in " + lp.packageName + " mode=" + mode);
    }

    private static boolean allowed(String pkg) {
        for (String a : ALLOW) if (a.equals(pkg)) return true;
        return false;
    }

    private static String readMode() {
        BufferedReader r = null;
        try {
            File f = new File(MODE_FILE);
            if (!f.exists()) return "kr";
            r = new BufferedReader(new FileReader(f));
            String line = r.readLine();
            if (line == null) return "kr";
            line = line.trim().toLowerCase();
            if (line.isEmpty()) return "kr";
            // 只接受已知关键字，其余一律按默认处理（防止文件被写脏）
            if (!line.matches("^(kr|hide|off|kr props|hide props|props)$")) return "kr";
            return line;
        } catch (Throwable t) {
            return "kr";
        } finally {
            try { if (r != null) r.close(); } catch (Throwable ignored) { }
        }
    }

    private static Class<?> safeClass(XC_LoadPackage.LoadPackageParam lp, String name) {
        try { return XposedHelpers.findClass(name, lp.classLoader); } catch (Throwable t) { return null; }
    }

    private static void hook(Class<?> c, String name, final Object value) {
        try {
            XposedHelpers.findAndHookMethod(c, name, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) { p.setResult(value); }
            });
        } catch (Throwable ignored) { }
    }

    private static void hook(Class<?> c, String name, final Object value, Class<?> arg) {
        try {
            XposedHelpers.findAndHookMethod(c, name, arg, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) { p.setResult(value); }
            });
        } catch (Throwable ignored) { }
    }

    private static void hookSystemProperties(XC_LoadPackage.LoadPackageParam lp, final boolean hide) {
        Class<?> sp = safeClass(lp, "android.os.SystemProperties");
        if (sp == null) return;
        XC_MethodHook cb = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                try {
                    if (p.args == null || p.args.length < 1 || !(p.args[0] instanceof String)) return;
                    String k = (String) p.args[0];
                    if (k.startsWith("gsm.sim.operator.numeric")) p.setResult(hide ? "" : "45005");
                    else if (k.startsWith("gsm.sim.operator.iso-country")) p.setResult(hide ? "" : "kr");
                    else if (k.startsWith("gsm.sim.operator.alpha")) p.setResult(hide ? "" : "SK Telecom");
                    else if (k.startsWith("gsm.sim.state")) p.setResult(hide ? "ABSENT" : "READY");
                    else if (k.startsWith("gsm.operator.numeric")) p.setResult(hide ? "" : "45005");
                    else if (k.startsWith("gsm.operator.iso-country")) p.setResult(hide ? "" : "kr");
                    else if (k.startsWith("gsm.operator.alpha")) p.setResult(hide ? "" : "SK Telecom");
                    else if (k.startsWith("gsm.operator.isroaming")) p.setResult("false");
                } catch (Throwable ignored) { }
            }
        };
        try { XposedHelpers.findAndHookMethod(sp, "get", String.class, cb); } catch (Throwable ignored) { }
        try { XposedHelpers.findAndHookMethod(sp, "get", String.class, String.class, cb); } catch (Throwable ignored) { }
    }
}
