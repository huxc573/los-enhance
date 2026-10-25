package io.github.huxc573.losenhance;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class CloneTransaction {
    private CloneTransaction() {
    }

    public static final class Step {
        public final String detail;
        public final String name;
        public final boolean ok;

        Step(String str, boolean z, String str2) {
            this.name = str;
            this.ok = z;
            this.detail = str2;
        }
    }

    public static final class Result {
        public String error;
        public boolean rolledBack;
        public final List<Step> steps = new ArrayList();
        public final int userId;

        Result(int i, boolean z) {
            this.userId = i;
            this.rolledBack = z;
        }

        public boolean ok() {
            return this.userId > 0 && !this.rolledBack;
        }

        public String brief() {
            if (ok()) {
                return "分身 " + this.userId + " 创建成功";
            }
            StringBuilder sb = new StringBuilder();
            String str = this.error;
            if (str == null) {
                str = "创建失败";
            }
            sb.append(str);
            if (this.rolledBack) {
                sb.append("（已回滚，用户已删除）");
            }
            return sb.toString();
        }

        public String detailText() {
            StringBuilder sb = new StringBuilder();
            for (Step step : this.steps) {
                sb.append(step.ok ? "✓ " : "✗ ").append(step.name);
                if (step.detail != null && step.detail.length() > 0) {
                    sb.append(" — ").append(step.detail);
                }
                sb.append('\n');
            }
            if (this.rolledBack) {
                sb.append("\n已回滚：刚创建的分身用户已删除，系统状态未改变。\n");
            }
            return sb.toString();
        }
    }

    public static boolean bootCompleted() {
        try {
            System.getProperty("os.name");
            Clones.Out outRun = Clones.run("getprop sys.boot_completed");
            return outRun.ok() && outRun.text != null && outRun.text.trim().startsWith("1");
        } catch (Throwable th) {
            return false;
        }
    }

    public static Result createProfile(String str) {
        int iLastCreatedUserId = -1;
        Result result = new Result(-1, false);
        if (!bootCompleted()) {
            result.error = "系统尚未启动完成（sys.boot_completed != 1），为安全起见暂不创建分身";
            result.steps.add(new Step("开机完成检查", false, "sys.boot_completed 未就绪"));
            return result;
        }
        result.steps.add(new Step("开机完成检查", true, "sys.boot_completed=1"));
        try {
            Clones.Out outCreate = Clones.create(str);
            result.steps.add(new Step("创建 clone 用户", outCreate.ok(), outCreate.ok() ? "" : outCreate.brief()));
            if (!outCreate.ok()) {
                result.error = "创建用户失败：" + outCreate.brief();
                return result;
            }
            iLastCreatedUserId = Clones.lastCreatedUserId(outCreate);
            if (iLastCreatedUserId <= 0) {
                result.error = "创建用户成功但拿不到 id，无法继续";
                ALog.log("CloneTransaction: 建用户成功但解析不到 id！输出=" + outCreate.text);
                return result;
            }
            Result result2 = new Result(iLastCreatedUserId, false);
            try {
                result2.steps.add(new Step("创建 clone 用户", true, "id=" + iLastCreatedUserId));
                try {
                    result2.steps.add(new Step("安装官方必装组件", true, "补装 " + Clones.ensureRequired(iLastCreatedUserId) + " 个"));
                } catch (Throwable th) {
                    result2.steps.add(new Step("安装官方必装组件", false, String.valueOf(th)));
                }
                try {
                    result2.steps.add(new Step("精简非白名单系统应用", true, "卸掉 " + Clones.trim(iLastCreatedUserId) + " 个"));
                } catch (Throwable th2) {
                    result2.steps.add(new Step("精简非白名单系统应用", false, String.valueOf(th2)));
                }
                try {
                    Clones.Out outRun = Clones.run("am start-user " + iLastCreatedUserId);
                    boolean zOk = outRun.ok();
                    result2.steps.add(new Step("启动分身用户", zOk, zOk ? "" : outRun.brief()));
                    if (!zOk) {
                        result2 = rollback(result2, "启动分身失败：" + outRun.brief());
                        return result2;
                    }
                    String strSanityCheck = sanityCheck(iLastCreatedUserId);
                    if (strSanityCheck != null) {
                        result2.steps.add(new Step("创建后健康自检", false, strSanityCheck));
                        return rollback(result2, "自检未通过：" + strSanityCheck);
                    }
                    result2.steps.add(new Step("创建后健康自检", true, "目录与白名单正常"));
                    try {
                        result2.steps.add(new Step("记录系统日志", Clones.run("log -t LOSEnhance clone-created id=" + iLastCreatedUserId).ok(), ""));
                    } catch (Throwable th3) {
                    }
                    result2.steps.add(new Step("完成", true, ""));
                    return result2;
                } catch (Throwable th4) {
                    return rollback(result2, "启动分身异常：" + th4);
                }
            } catch (Throwable th5) {
                if (iLastCreatedUserId > 0) {
                    return rollback(result2, "未预期异常：" + th5);
                }
                result2.error = "未预期异常：" + th5;
                return result2;
            }
        } catch (Throwable th6) {
            ALog.log("clone transaction failed: " + th6);
        }
        Result fail = new Result(0, true);
        fail.error = "创建失败（未预期异常）";
        return fail;
    }

    public static String sanityCheck(int i) {
        int i2;
        if (i <= 0) {
            return "id 非法";
        }
        try {
            Clones.Out outRun = Clones.run("ls /data/user/" + i + " | wc -l");
            if (!outRun.ok()) {
                return "无法读取 /data/user/" + i;
            }
            try {
                i2 = Integer.parseInt(outRun.text.trim());
            } catch (Throwable th) {
                i2 = -1;
            }
            if (i2 == 0) {
                ALog.log("sanityCheck: /data/user/" + i + " 目录为空（可能还没初始化）");
            } else if (i2 > 0 && i2 < 5) {
                return "/data/user/" + i + " 只有 " + i2 + " 个条目（疑似残缺用户）";
            }
            try {
                HashSet hashSet = new HashSet(Clones.systemPackages(i));
                String[] strArr = {"com.android.permissioncontroller"};
                for (int i3 = 0; i3 < 1; i3++) {
                    String str = strArr[i3];
                    if (!hashSet.contains(str)) {
                        return "关键组件缺失：" + str + "（缺此包会导致 system_server 崩）";
                    }
                }
                return null;
            } catch (Throwable th2) {
                return "包检查异常：" + th2;
            }
        } catch (Throwable th3) {
            return "目录检查异常：" + th3;
        }
    }

    private static Result rollback(Result result, String str) {
        result.error = str;
        result.steps.add(new Step("触发回滚", true, str));
        try {
            Clones.Out outRun = Clones.run("am stop-user -f " + result.userId + " 2>/dev/null; pm remove-user " + result.userId);
            result.rolledBack = outRun.ok();
            result.steps.add(new Step("删除残缺用户 " + result.userId, outRun.ok(), outRun.ok() ? "已删除" : "删除失败：" + outRun.brief()));
            if (!outRun.ok()) {
                ALog.log("CloneTransaction 回滚失败！需要人工处理用户 " + result.userId + "：" + outRun.brief());
            }
        } catch (Throwable th) {
            result.steps.add(new Step("删除残缺用户 " + result.userId, false, String.valueOf(th)));
            ALog.log("CloneTransaction 回滚异常：" + th);
        }
        ALog.log("CloneTransaction 结果：" + result.brief() + " / " + str);
        return result;
    }
}
