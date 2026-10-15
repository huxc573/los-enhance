package io.github.huxc573.losenhance;

import android.content.Context;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
public final class AppLabel {
    private static final String BUBBLE_TEXT_VIEW = "com.android.launcher3.BubbleTextView";
    private static final Map<String, String> sUserNames = new HashMap();

    private AppLabel() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            Xp.hookAllMethods(Xp.findClass(BUBBLE_TEXT_VIEW, classLoader), "applyIconAndLabel", new Xp.Hook() { // from class: io.github.huxc573.losenhance.AppLabel.1
                @Override // io.github.huxc573.losenhance.Xp.Hook
                protected void after(Xp.HookParam hookParam) {
                    try {
                        AppLabel.apply(hookParam);
                    } catch (Throwable th) {
                        L.log("applabel: " + th);
                    }
                }
            });
            L.log("hooked com.android.launcher3.BubbleTextView.applyIconAndLabel");
        } catch (Throwable th) {
            L.log("cannot hook BubbleTextView: " + th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void apply(Xp.HookParam hookParam) {
        Object obj;
        String strPackageOf;
        String strUserLabel;
        if (hookParam.args == null || hookParam.args.length != 1 || hookParam.args[0] == null || (strPackageOf = packageOf((obj = hookParam.args[0]))) == null) {
            return;
        }
        int iUserIdOf = userIdOf(obj);
        String strAppDisplayName = Config.appDisplayName(iUserIdOf, strPackageOf);
        if (strAppDisplayName == null || strAppDisplayName.length() == 0) {
            if (!(hookParam.thisObject instanceof TextView) || (strUserLabel = userLabel(((TextView) hookParam.thisObject).getContext(), iUserIdOf)) == null || strUserLabel.length() == 0) {
                return;
            }
            CharSequence text = ((TextView) hookParam.thisObject).getText();
            String string = text == null ? "" : text.toString();
            int iIndexOf = string.indexOf(183);
            if (iIndexOf > 0) {
                string = string.substring(0, iIndexOf);
            }
            if (string.length() == 0) {
                return;
            } else {
                strAppDisplayName = string + "·" + strUserLabel;
            }
        }
        if (hookParam.thisObject instanceof TextView) {
            ((TextView) hookParam.thisObject).setText(strAppDisplayName);
            L.log("applabel: " + strPackageOf + "@" + iUserIdOf + " -> " + strAppDisplayName);
        }
    }

    private static String userLabel(Context context, int i) {
        String strCloneName = Config.cloneName(i);
        if (strCloneName == null || strCloneName.length() <= 0) {
            String str = i + "";
            Map<String, String> map = sUserNames;
            if (map.containsKey(str)) {
                return map.get(str);
            }
            String str2 = null;
            try {
                Object systemService = context.getSystemService("user");
                Object objInvoke = systemService.getClass().getMethod("getUserInfo", Integer.TYPE).invoke(systemService, Integer.valueOf(i));
                if (objInvoke != null) {
                    Object obj = objInvoke.getClass().getField("name").get(objInvoke);
                    if (obj instanceof String) {
                        str2 = (String) obj;
                    }
                }
            } catch (Throwable th) {
                L.log("applabel usernamereflect: " + th);
            }
            sUserNames.put(str, str2);
            return str2;
        }
        sUserNames.put(i + "", strCloneName);
        return strCloneName;
    }

    private static String packageOf(Object obj) {
        try {
            Object objCallMethod = Xp.callMethod(obj, "getTargetComponent", new Object[0]);
            if (objCallMethod != null) {
                Object objCallMethod2 = Xp.callMethod(objCallMethod, "getPackageName", new Object[0]);
                if (objCallMethod2 instanceof String) {
                    return (String) objCallMethod2;
                }
                return null;
            }
            return null;
        } catch (Throwable th) {
            return null;
        }
    }

    private static int userIdOf(Object obj) {
        try {
            Object objectField = Xp.getObjectField(obj, "user");
            if (objectField != null) {
                Object objCallMethod = Xp.callMethod(objectField, "getIdentifier", new Object[0]);
                if (objCallMethod instanceof Integer) {
                    return ((Integer) objCallMethod).intValue();
                }
            }
        } catch (Throwable th) {
        }
        return 0;
    }
}
