# -*- coding: utf-8 -*-
"""vc44：桌面长按菜单（OptionsPopupView）恢复原生 —— 去掉一切注入，只留只读采样。

改动：
1. hookDesktopOptions 整段重写为「只读探针」：不再 hook 构造器、不再注入视图、
   不再扫 dragLayer。只 log getOptions 返回的 OptionItem 详情，
   以及弹窗里每一项的实际文字（用于核对原生 4 项）。
2. onMenuOptionAdded 里针对 OptionsPopup 的注入调用去掉。
3. AndroidManifest 版本号 43 -> 44。
"""
import io, sys

SRC = '/workspace/l3/mod/src/com/eta/l3grid/RecentsLock.java'
MAN = '/workspace/l3/mod/AndroidManifest.xml'

START = '    /* L3PROBE（v31）：桌面长按空白处的选项菜单实际是'
END = '    private static void hookApplicationContext(ClassLoader cl) {'

NEW_HOOK = '''    /* L3PROBE（v44）：桌面长按空白处的菜单是 com.android.launcher3.views.OptionsPopupView。
       vc44 起这里只做**只读**采样——不新增、不删除、不改名任何一项，
       桌面长按菜单与原生完全一致（原生 4 项：壁纸与风格 / 微件 / 应用列表 / 主屏幕设置）。
       采样结果写日志，用来核对原生项的文字、顺序与样式，供后续「在应用列表下面插一项」用。 */
    private static void hookDesktopOptions(ClassLoader cl) {
        try {
            Class<?> c = Xp.findClass(
                    "com.android.launcher3.views.OptionsPopupView", cl);
            Xp.hookAllMethods(c, "getOptions", new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam param) {
                    try {
                        Object r = param.getResult();
                        if (r instanceof List) {
                            List<?> l = (List<?>) r;
                            log("desktop native options(" + l.size() + ")");
                            for (int i = 0; i < l.size(); i++) {
                                log("  option[" + i + "] " + objBrief(l.get(i)));
                            }
                        } else {
                            log("desktop options result: "
                                    + (r == null ? "null" : r.getClass().getName()));
                        }
                    } catch (Throwable t) {
                        log("desktop options after: " + t);
                    }
                }
            });
            Xp.hookAllMethods(c, "assignMarginsAndBackgrounds", new Xp.Hook() {
                @Override
                protected void after(Xp.HookParam param) {
                    try {
                        dumpPopupItems(param.thisObject);
                    } catch (Throwable t) {
                        log("desktop margins hook: " + t);
                    }
                }
            });
            log("hooked desktop OptionsPopupView (read-only probe)");
        } catch (Throwable t) {
            log("cannot hook desktop OptionsPopupView: " + t);
        }
    }

    /** 只读：逐条打印弹窗里的文字（不改动任何视图），用于核对原生菜单项。 */
    private static void dumpPopupItems(Object popup) {
        if (!(popup instanceof View)) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        collectTexts((View) popup, 0, sb, new int[]{0});
        log("desktop popup items:\\n" + sb);
    }

    private static void collectTexts(View v, int depth, StringBuilder sb, int[] budget) {
        if (v == null || depth > 8 || budget[0] > 80) {
            return;
        }
        budget[0]++;
        for (int i = 0; i < depth; i++) {
            sb.append("  ");
        }
        sb.append(v.getClass().getSimpleName());
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            sb.append('"').append(cs == null ? "" : cs).append('"');
        }
        sb.append('\\n');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectTexts(g.getChildAt(i), depth + 1, sb, budget);
            }
        }
    }

    /** 反射打印一个对象的字段（OptionItem 的 label / labelRes / id 等）。 */
    private static String objBrief(Object o) {
        if (o == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(o.getClass().getSimpleName()).append('{');
        try {
            Class<?> k = o.getClass();
            while (k != null && k != Object.class) {
                java.lang.reflect.Field[] fs = k.getDeclaredFields();
                for (int i = 0; i < fs.length; i++) {
                    java.lang.reflect.Field f = fs[i];
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    f.setAccessible(true);
                    sb.append(f.getName()).append('=');
                    Object v = f.get(o);
                    if (v == null || v instanceof CharSequence || v instanceof Number
                            || v instanceof Boolean) {
                        sb.append(v);
                    } else {
                        sb.append(v.getClass().getSimpleName());
                    }
                    sb.append(' ');
                }
                k = k.getSuperclass();
            }
        } catch (Throwable t) {
            sb.append('<').append(t).append('>');
        }
        sb.append('}');
        return sb.toString();
    }

'''

OLD_CALL = '''        if (menuView.getClass().getName().contains("OptionsPopup")) {
            /* 桌面长按空白处菜单里的「一键锁屏」受设置页开关控制 */
            if (Config.lockScreenEnabled()) {
                injectLockScreenItem(menuView);
            }
            return;
        }'''
NEW_CALL = '''        if (menuView.getClass().getName().contains("OptionsPopup")) {
            /* vc44：桌面长按菜单恢复原生，注入暂停（只读采样见 hookDesktopOptions） */
            return;
        }'''

MISSING = []

src = io.open(SRC, encoding='utf-8').read()

a = src.find(START)
b = src.find(END)
if a < 0 or b < 0 or b <= a:
    MISSING.append('hookDesktopOptions range')
else:
    src = src[:a] + NEW_HOOK + src[b:]

if OLD_CALL not in src:
    MISSING.append('onMenuOptionAdded OptionsPopup branch')
else:
    src = src.replace(OLD_CALL, NEW_CALL, 1)

if MISSING:
    print('MISSING=%r' % MISSING)
    sys.exit(1)

io.open(SRC, 'w', encoding='utf-8').write(src)

man = io.open(MAN, encoding='utf-8').read()
man2 = man.replace('android:versionCode="43"', 'android:versionCode="44"')
man2 = man2.replace('android:versionName="4.3"', 'android:versionName="4.4"')
if man2 == man:
    print('MISSING=[manifest version]')
    sys.exit(1)
io.open(MAN, 'w', encoding='utf-8').write(man2)

print('patched OK')
