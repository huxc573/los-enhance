# -*- coding: utf-8 -*-
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:90])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


# ------------------------------------------------ 日志页：字号加减放在页面上
font_row = '''        <!-- 字号：页面上直接加减，不用进菜单 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/log_font_label"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView
                android:id="@+id/btn_font_minus"
                style="@style/OutlineButton"
                android:layout_marginStart="5dp"
                android:gravity="center"
                android:minWidth="32dp"
                android:text="-" />

            <TextView
                android:id="@+id/tv_log_font"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:gravity="center"
                android:minWidth="30dp"
                android:textColor="@color/brand"
                android:textSize="13sp"
                android:textStyle="bold" />

            <TextView
                android:id="@+id/btn_font_plus"
                style="@style/OutlineButton"
                android:gravity="center"
                android:minWidth="32dp"
                android:text="+" />
        </LinearLayout>

'''

patch('app/src/main/res/layout/fragment_log.xml', [
 ('''        <!-- 分类 -->''', font_row + '''        <!-- 分类 -->''', 1),
])

patch(base + 'LogFragment.java', [
 ("""    /** 日志字号档位，共用一个偏好文件（small / middle / large）。 */
    private static final String KEY_LOG_FONT = "log_font_size";""",
  """    /** 日志字号（sp）：页面上用 - / + 调，范围 FONT_MIN..FONT_MAX。 */
    private static final String KEY_LOG_FONT_SP = "log_font_sp";
    /** 老的三档偏好，只在迁移时读一次。 */
    private static final String KEY_LOG_FONT = "log_font_size";
    private static final float FONT_MIN = 8f;
    private static final float FONT_MAX = 16f;
    private static final float FONT_STEP = 1f;
    private static final float FONT_DEFAULT = 10f;
    private TextView fontValue;""", 1),
 ("""        // 说明不再占版面：长按弹一条临时气泡""",
  """        // 字号：- / + 直接在页面上调，改完立刻套到已经铺出来的行
        fontValue = view.findViewById(R.id.tv_log_font);
        View fontMinus = view.findViewById(R.id.btn_font_minus);
        View fontPlus = view.findViewById(R.id.btn_font_plus);
        if (fontMinus != null) {
            fontMinus.setOnClickListener(v -> stepFont(-FONT_STEP));
        }
        if (fontPlus != null) {
            fontPlus.setOnClickListener(v -> stepFont(FONT_STEP));
        }
        showFontValue();

        // 说明不再占版面：长按弹一条临时气泡""", 1),
 ("""    public void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.log_menu);
        String cur = fontKey();
        MenuItem now = popup.getMenu().findItem("small".equals(cur) ? R.id.log_font_small
                : "large".equals(cur) ? R.id.log_font_large : R.id.log_font_middle);
        if (now != null) {
            now.setChecked(true);
        }
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.log_refresh) {
                renderLimit = RENDER_PAGE;
                render();
                if (scroll != null) {
                    scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
                }
                return true;
            }
            if (id == R.id.log_font_small || id == R.id.log_font_middle
                    || id == R.id.log_font_large) {
                String key = id == R.id.log_font_small ? "small"
                        : id == R.id.log_font_large ? "large" : "middle";
                Context ctx = getContext();
                if (ctx != null) {
                    ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                            .edit().putString(KEY_LOG_FONT, key).apply();
                }
                applyFont();
                Toast.makeText(requireContext(), getString(R.string.log_font_saved,
                        getString(id == R.id.log_font_small ? R.string.log_font_small
                                : id == R.id.log_font_large ? R.string.log_font_large
                                : R.string.log_font_middle)), Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
        popup.show();
    }

    /** 字号偏好（默认「小」：日志能显示得越多越好）。 */
    private String fontKey() {
        Context ctx = getContext();
        if (ctx == null) {
            return "middle";
        }
        return ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LOG_FONT, "small");
    }

    private float fontSp() {
        String k = fontKey();
        if ("small".equals(k)) {
            return 10f;
        }
        return "large".equals(k) ? 13f : 11f;
    }""",
  """    public void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.log_menu);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.log_refresh) {
                renderLimit = RENDER_PAGE;
                render();
                if (scroll != null) {
                    scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
                }
                return true;
            }
            return false;
        });
        popup.show();
    }

    /**
     * 当前字号（sp）：优先用 {@code log_font_sp}；没有就把老的三档
     * （small / middle / large）映射过来，默认「小」——日志能显示得越多越好。
     */
    private float fontSp() {
        Context ctx = getContext();
        if (ctx == null) {
            return FONT_DEFAULT;
        }
        android.content.SharedPreferences sp =
                ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE);
        if (sp.contains(KEY_LOG_FONT_SP)) {
            return clampFont(sp.getFloat(KEY_LOG_FONT_SP, FONT_DEFAULT));
        }
        String old = sp.getString(KEY_LOG_FONT, "");
        float v = "small".equals(old) ? 10f : "large".equals(old) ? 13f : FONT_DEFAULT;
        return clampFont(v);
    }

    private static float clampFont(float v) {
        return v < FONT_MIN ? FONT_MIN : (v > FONT_MAX ? FONT_MAX : v);
    }

    /** 加减字号：存偏好 → 立刻套到已铺出来的行 → 更新页面上的数字。 */
    private void stepFont(float delta) {
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        float v = clampFont(fontSp() + delta);
        ctx.getSharedPreferences(SettingsFragment.PREFS, Context.MODE_PRIVATE)
                .edit().putFloat(KEY_LOG_FONT_SP, v).apply();
        applyFont();
        showFontValue();
    }

    private void showFontValue() {
        if (fontValue != null) {
            fontValue.setText(String.valueOf((int) fontSp()));
        }
    }""", 1),
])

# 菜单里只留刷新
patch('app/src/main/res/menu/log_menu.xml', [
 ("""<!-- 运行日志右上「⋮」菜单：刷新 + 日志字号（小 / 中 / 大） -->""",
  """<!-- 运行日志右上「⋮」菜单：只留刷新（字号改在页面上用 - / + 调） -->""", 1),
 ("""
    <item
        android:id="@+id/log_font"
        android:title="@string/log_menu_font">
        <menu>
            <group android:checkableBehavior="single">
                <item
                    android:id="@+id/log_font_small"
                    android:title="@string/log_font_small" />
                <item
                    android:id="@+id/log_font_middle"
                    android:title="@string/log_font_middle" />
                <item
                    android:id="@+id/log_font_large"
                    android:title="@string/log_font_large" />
            </group>
        </menu>
    </item>
""", "", 1),
])

# ------------------------------------------------ 定时页：上下合并成一份时间表
patch('app/src/main/res/layout/fragment_schedule.xml', [
 ("""            <LinearLayout
                android:id="@+id/row_schedule_time"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="5dp"
                android:background="?attr/selectableItemBackground"
                android:clickable="true"
                android:focusable="true"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingTop="3dp"
                android:paddingBottom="3dp">

                <TextView
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:text="@string/schedule_time"
                    android:textColor="@color/text_primary"
                    android:textSize="14sp" />

                <TextView
                    android:id="@+id/tv_schedule_time"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:textColor="@color/brand"
                    android:textSize="16sp"
                    android:textStyle="bold" />
            </LinearLayout>

""", "", 1),
 ("""                <TextView
                    android:id="@+id/btn_add_slot"
                    style="@style/OutlineButton"
                    android:text="@string/schedule_slot_add" />""",
  """                <TextView
                    android:id="@+id/btn_add_slot"
                    style="@style/OutlineButton"
                    android:gravity="center"
                    android:minWidth="34dp"
                    android:text="+" />""", 1),
])

patch(base + 'ScheduleFragment.java', [
 ("""    private TextView timeView;
    private android.widget.LinearLayout slotBox;""",
  """    private android.widget.LinearLayout slotBox;""", 1),
 ("""        sw = view.findViewById(R.id.sw_schedule);
        timeView = view.findViewById(R.id.tv_schedule_time);""",
  """        sw = view.findViewById(R.id.sw_schedule);""", 1),
 ("""        view.findViewById(R.id.row_schedule_time).setOnClickListener(v -> pickTime());

""", "", 1),
 ("""    private void pickTime() {
        new TimePickerDialog(requireContext(), (v, h, m) -> {
            ScheduleStore.save(requireContext(), ScheduleStore.enabled(requireContext()), h, m);
            ScheduleStore.reschedule(requireContext());
            render();
        }, ScheduleStore.hour(requireContext()), ScheduleStore.minute(requireContext()), true).show();
    }

""", "", 1),
 ("""        if (timeView == null || !isAdded()) {
            return;
        }
        timeView.setText(String.format(Locale.getDefault(), "%02d:%02d",
                ScheduleStore.hour(requireContext()), ScheduleStore.minute(requireContext())));
""",
  """        if (!isAdded()) {
            return;
        }
""", 1),
])

patch('app/src/main/res/values/strings.xml', [
 ('    <string name="schedule_slot_add">+ 加一个时间</string>', '', 1),
 ('    <string name="schedule_time">执行时间</string>\n', '', 1),
 ('    <string name="log_font_small">小</string>\n', '', 1),
 ('    <string name="log_font_middle">中</string>\n', '', 1),
 ('    <string name="log_font_large">大</string>\n', '', 1),
 ('    <string name="log_font_saved">日志字号：%1$s</string>',
  '    <string name="log_font_label">字号</string>', 1),
])
