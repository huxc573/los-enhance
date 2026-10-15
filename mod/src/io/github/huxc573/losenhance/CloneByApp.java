package io.github.huxc573.losenhance;

import java.util.HashSet;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class CloneByApp {
    private static final int OFFICIAL_INSTALL_FLAGS = 4194304;

    private CloneByApp() {
    }

    public static int addAppClone(String str, String str2, List<String> list) {
        if (str == null || str.length() == 0) {
            add(list, "包名为空");
            return -1;
        }
        if (!Clones.installedPackages(0).contains(str)) {
            add(list, "主用户未安装 " + str);
            return -1;
        }
        int appCloneUser = getAppCloneUser(str, list);
        if (appCloneUser <= 0) {
            return -1;
        }
        Clones.Out outInstallAppWithFlags = Clones.installAppWithFlags(appCloneUser, str, OFFICIAL_INSTALL_FLAGS);
        if (!outInstallAppWithFlags.ok()) {
            add(list, "装 " + str + " 到 " + appCloneUser + " 失败：" + outInstallAppWithFlags.brief());
            return -1;
        }
        if (str2 != null && str2.length() > 0) {
            Clones.setAppCloneLabel(appCloneUser, str, str2);
        }
        return appCloneUser;
    }

    private static int getAppCloneUser(String str, List<String> list) {
        for (Clones.Profile profile : Clones.list(null)) {
            if (profile != null && profile.id > 0 && !Clones.installedPackages(profile.id).contains(str)) {
                return profile.id;
            }
        }
        CloneTransaction.Result resultCreateProfile = CloneTransaction.createProfile(Clones.nextDefaultName(Clones.list(null)));
        if (!resultCreateProfile.ok()) {
            add(list, resultCreateProfile.brief());
            for (CloneTransaction.Step step : resultCreateProfile.steps) {
                if (!step.ok) {
                    add(list, "  ✗ " + step.name + ((step.detail == null || step.detail.length() <= 0) ? "" : "：" + step.detail));
                }
            }
            return -1;
        }
        return resultCreateProfile.userId;
    }

    public static boolean removeAppClone(String str, int i, List<String> list) {
        if (str == null || i <= 0) {
            add(list, "参数无效");
            return false;
        }
        HashSet hashSet = new HashSet(Clones.thirdPartyPackages(i));
        Clones.Out outUninstallApp = Clones.uninstallApp(i, str);
        if (!outUninstallApp.ok()) {
            add(list, "卸载失败：" + outUninstallApp.brief());
            return false;
        }
        hashSet.remove(str);
        hashSet.remove("io.github.huxc573.losenhance");
        if (hashSet.isEmpty()) {
            Clones.remove(i);
            return true;
        }
        return true;
    }

    private static void add(List<String> list, String str) {
        if (list != null) {
            list.add(str);
        }
    }
}
