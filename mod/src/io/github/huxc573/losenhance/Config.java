package io.github.huxc573.losenhance;

import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public final class Config {
    public static final String APPNAME_PREFIX = "appname_";
    public static final String CLONENAME_PREFIX = "clonename_";
    public static final int DEFAULT_COLS = 3;
    public static final int DEFAULT_FOLDER_ALPHA = 0;
    public static final int DEFAULT_ROWS = 5;
    public static final String KEY_5G_OFF_SLOT0 = "net_5g_off_slot0";
    public static final String KEY_5G_OFF_SLOT1 = "net_5g_off_slot1";
    public static final String KEY_CLEAR_ALL_BTN = "clear_all_button_enabled";
    public static final String KEY_CLEAR_ALL_LONGPRESS = "clear_all_longpress_running_services";
    public static final String KEY_CLONE_SHARE_MEDIA = "clone_share_media";
    public static final String KEY_COLS = "folder_cols";
    public static final String KEY_FOLDER_BG_ALPHA = "folder_bg_alpha";
    public static final String KEY_FULL_SHOT = "fullscreenshot_enabled";
    public static final String KEY_LOCKSCREEN_ENABLED = "lockscreen_widget_enabled";
    public static final String KEY_LOCK_BADGE = "lock_badge_enabled";
    public static final String KEY_LOCK_ENABLED = "task_lock_enabled";
    public static final String KEY_LOCK_ENTRY_DRAWER = "lock_entry_drawer";
    public static final String KEY_LOCK_ENTRY_MENU = "lock_entry_menu";
    public static final String KEY_LOCK_ENTRY_SHORTCUT = "lock_entry_shortcut";
    public static final String KEY_LOCK_UNRESTRICTED = "task_lock_unrestricted";
    public static final String KEY_RENAME_SHOT = "menu_screenshot_rename";
    public static final String KEY_ROWS = "folder_rows";
    public static final String KEY_THREE_FINGER = "three_finger_screenshot_enabled";
    public static final String KEY_THREE_FINGER_SWALLOW = "three_finger_swallow";
    public static final int MAX_SIM_SLOTS = 4;
    public static final String MODULE_PKG = "io.github.huxc573.losenhance";
    public static final String PREFS_NAME = "losenhance";
    private static int sCols = 3;
    private static int sRows = 5;
    private static boolean sLockEnabled = true;
    private static boolean sLockUnres = true;
    private static boolean sLockEntryDrawer = true;
    private static boolean sLockEntryShortcut = true;
    private static boolean sLockEntryMenu = true;
    private static int sFolderAlpha = 0;
    private static boolean sClearAllBtn = true;
    private static boolean sFullShot = true;
    private static boolean sRenameShot = true;
    private static boolean sThreeFinger = true;
    private static boolean sThreeFingerSwallow = true;
    private static boolean sClearAllLongPress = false;
    private static boolean sCloneShareMedia = false;
    private static boolean sLockBadge = true;
    private static final Boolean[] s5gOff = new Boolean[4];
    private static final Map<String, String> sAppNames = new HashMap();
    private static final Map<String, String> sCloneNames = new HashMap();
    private static String sInfo = "default";
    private static volatile long sAppNamesAt = 0;

    private Config() {
    }

    public static void reload() {
        char c;
        try {
            SharedPreferences remotePreferences = Xp.api().getRemotePreferences(PREFS_NAME);
            sCols = clamp(remotePreferences.getInt(KEY_COLS, 3));
            sRows = clamp(remotePreferences.getInt(KEY_ROWS, 5));
            sLockEnabled = remotePreferences.getBoolean(KEY_LOCK_ENABLED, true);
            sLockUnres = remotePreferences.getBoolean(KEY_LOCK_UNRESTRICTED, true);
            boolean z = remotePreferences.getBoolean(KEY_LOCKSCREEN_ENABLED, true);
            sLockEntryDrawer = remotePreferences.getBoolean(KEY_LOCK_ENTRY_DRAWER, z);
            sLockEntryShortcut = remotePreferences.getBoolean(KEY_LOCK_ENTRY_SHORTCUT, z);
            sLockEntryMenu = remotePreferences.getBoolean(KEY_LOCK_ENTRY_MENU, z);
            sFolderAlpha = clampAlpha(remotePreferences.getInt(KEY_FOLDER_BG_ALPHA, 0));
            sClearAllBtn = remotePreferences.getBoolean(KEY_CLEAR_ALL_BTN, true);
            sFullShot = remotePreferences.getBoolean(KEY_FULL_SHOT, true);
            sRenameShot = remotePreferences.getBoolean(KEY_RENAME_SHOT, true);
            sThreeFinger = remotePreferences.getBoolean(KEY_THREE_FINGER, true);
            sThreeFingerSwallow = remotePreferences.getBoolean(KEY_THREE_FINGER_SWALLOW, true);
            sCloneShareMedia = remotePreferences.getBoolean(KEY_CLONE_SHARE_MEDIA, false);
            sClearAllLongPress = remotePreferences.getBoolean(KEY_CLEAR_ALL_LONGPRESS, false);
            sLockBadge = remotePreferences.getBoolean(KEY_LOCK_BADGE, true);
            Map<String, ?> all = remotePreferences.getAll();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                Object obj = all == null ? null : all.get(fiveGOffKey(i));
                Boolean[] boolArr = s5gOff;
                Boolean bool = obj instanceof Boolean ? (Boolean) obj : null;
                boolArr[i] = bool;
                if (bool == null) {
                    c = 'x';
                } else {
                    c = bool.booleanValue() ? '1' : '0';
                }
                sb.append(c);
            }
            sAppNames.clear();
            if (all != null) {
                for (Map.Entry<String, ?> entry : all.entrySet()) {
                    String key = entry.getKey();
                    if (key != null && (entry.getValue() instanceof String)) {
                        if (key.startsWith(APPNAME_PREFIX)) {
                            sAppNames.put(key, (String) entry.getValue());
                        } else if (key.startsWith(CLONENAME_PREFIX)) {
                            sCloneNames.put(key, (String) entry.getValue());
                        }
                    }
                }
            }
            sAppNamesAt = SystemClock.uptimeMillis();
            sInfo = "cols=" + sCols + " rows=" + sRows + " lock=" + sLockEnabled + " folderAlpha=" + sFolderAlpha + " clearAll=" + sClearAllBtn + " clearAllLongPress=" + sClearAllLongPress + " lockBadge=" + sLockBadge + " 5goff=" + ((Object) sb) + " appNames=" + sAppNames.size() + " raw=" + dumpPrefs(remotePreferences);
        } catch (Throwable th) {
            sCols = 3;
            sRows = 5;
            sLockEnabled = true;
            sLockUnres = true;
            sLockEntryDrawer = true;
            sLockEntryShortcut = true;
            sLockEntryMenu = true;
            sFolderAlpha = 0;
            sClearAllBtn = true;
            sFullShot = true;
            sRenameShot = true;
            sThreeFinger = true;
            sThreeFingerSwallow = true;
            sClearAllLongPress = false;
            sLockBadge = true;
            Arrays.fill(s5gOff, (Object) null);
            sAppNames.clear();
            sInfo = "reload failed, using defaults: " + th;
        }
    }

    private static String dumpPrefs(SharedPreferences sharedPreferences) {
        try {
            Map<String, ?> all = sharedPreferences.getAll();
            if (all != null && !all.isEmpty()) {
                StringBuilder sb = new StringBuilder("{");
                for (Map.Entry<String, ?> entry : all.entrySet()) {
                    sb.append(entry.getKey());
                    sb.append("=");
                    sb.append(entry.getValue());
                    sb.append(" ");
                }
                sb.append("}");
                return sb.toString();
            }
            return "{}";
        } catch (Throwable th) {
            return "dump failed: " + th;
        }
    }

    private static int clamp(int i) {
        if (i < 1) {
            return 1;
        }
        if (i > 10) {
            return 10;
        }
        return i;
    }

    private static int clampAlpha(int i) {
        if (i < 0) {
            return 0;
        }
        if (i > 100) {
            return 100;
        }
        return i;
    }

    public static int folderBgAlpha255() {
        return (sFolderAlpha * 255) / 100;
    }

    public static int folderAlpha() {
        return sFolderAlpha;
    }

    public static boolean clearAllButton() {
        return sClearAllBtn;
    }

    public static boolean fullScreenshot() {
        return sFullShot;
    }

    public static boolean renameScreenshotMenu() {
        return sRenameShot;
    }

    public static boolean threeFingerShot() {
        return sThreeFinger;
    }

    public static boolean threeFingerSwallow() {
        return sThreeFingerSwallow;
    }

    public static boolean cloneShareMedia() {
        return sCloneShareMedia;
    }

    public static boolean clearAllLongPressRunningServices() {
        return sClearAllLongPress;
    }

    public static String fiveGOffKey(int i) {
        if (i <= 0) {
            return KEY_5G_OFF_SLOT0;
        }
        if (i == 1) {
            return KEY_5G_OFF_SLOT1;
        }
        return "net_5g_off_slot" + i;
    }

    public static Boolean fiveGOff(int i) {
        if (i < 0 || i >= 4) {
            return null;
        }
        return s5gOff[i];
    }

    public static String appNameKey(int i, String str) {
        return APPNAME_PREFIX + i + "_" + str;
    }

    public static String appDisplayName(int i, String str) {
        if (str == null) {
            return null;
        }
        if (SystemClock.uptimeMillis() - sAppNamesAt > 1000) {
            refreshAppNames();
        }
        return sAppNames.get(appNameKey(i, str));
    }

    public static String mapSystemLabel(String str) {
        boolean z;
        String strSubstring;
        if (str == null || str.length() == 0) {
            return null;
        }
        if (SystemClock.uptimeMillis() - sAppNamesAt > 1000) {
            refreshAppNames();
        }
        Map<String, String> map = sCloneNames;
        if (map == null || map.isEmpty()) {
            return null;
        }
        String[] strArr = {"克隆", "Clone", "分身"};
        int i = 0;
        while (true) {
            if (i >= 3) {
                z = false;
                break;
            }
            String str2 = strArr[i];
            if (!str.endsWith(str2) || str.length() <= str2.length()) {
                i++;
            } else {
                z = true;
                break;
            }
        }
        if (!z) {
            return null;
        }
        ArrayList arrayList = new ArrayList(map.keySet());
        Collections.sort(arrayList);
        int i2 = 0;
        while (true) {
            if (i2 >= 3) {
                strSubstring = null;
                break;
            }
            String str3 = strArr[i2];
            if (str.endsWith(str3) && str.length() > str3.length()) {
                strSubstring = str.substring(0, str.length() - str3.length());
                break;
            }
            i2++;
        }
        if (strSubstring == null || strSubstring.length() == 0) {
            return null;
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            String str4 = map.get((String) it.next());
            if (str4 != null && str4.length() != 0) {
                return strSubstring + "·" + str4;
            }
        }
        return null;
    }

    public static String cloneName(int i) {
        if (SystemClock.uptimeMillis() - sAppNamesAt > 1000) {
            refreshAppNames();
        }
        return sCloneNames.get(CLONENAME_PREFIX + i);
    }

    private static void refreshAppNames() {
        try {
            Map<String, ?> all = Xp.api().getRemotePreferences(PREFS_NAME).getAll();
            sAppNamesAt = SystemClock.uptimeMillis();
            if (all == null) {
                return;
            }
            HashMap map = new HashMap();
            HashMap map2 = new HashMap();
            for (Map.Entry<String, ?> entry : all.entrySet()) {
                String key = entry.getKey();
                if (key != null && (entry.getValue() instanceof String)) {
                    if (key.startsWith(APPNAME_PREFIX)) {
                        map.put(key, (String) entry.getValue());
                    } else if (key.startsWith(CLONENAME_PREFIX)) {
                        map2.put(key, (String) entry.getValue());
                    }
                }
            }
            Map<String, String> map3 = sAppNames;
            map3.clear();
            map3.putAll(map);
            Map<String, String> map4 = sCloneNames;
            map4.clear();
            map4.putAll(map2);
        } catch (Throwable th) {
        }
    }

    public static int cols() {
        return sCols;
    }

    public static int rows() {
        return sRows;
    }

    public static boolean lockEnabled() {
        return sLockEnabled;
    }

    public static boolean lockBadge() {
        return sLockBadge;
    }

    public static boolean lockEntryDrawer() {
        return sLockEntryDrawer;
    }

    public static boolean lockEntryShortcut() {
        return sLockEntryShortcut;
    }

    public static boolean lockEntryMenu() {
        return sLockEntryMenu;
    }

    public static boolean lockUnrestricted() {
        return sLockUnres;
    }

    public static String info() {
        return sInfo;
    }
}
