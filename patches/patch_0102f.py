# -*- coding: utf-8 -*-

def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:90])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


# ---------------- 日志页：把「⋮」从卡片工具行拿掉（挪到应用右上角） ----------------
patch('app/src/main/res/layout/fragment_log.xml', [
 ("""
            <TextView
                android:id="@+id/btn_log_more"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="5dp"
                android:background="?attr/selectableItemBackgroundBorderless"
                android:contentDescription="@string/log_menu_title"
                android:padding="3dp"
                android:text="@string/log_menu_dots"
                android:textColor="@color/text_secondary"
                android:textSize="15sp" />""", "", 1),
])

# ---------------- 行间距收紧：行内上下留白去掉、字体自带留白关掉 ----------------
patch('app/src/main/res/layout/item_log_line.xml', [
 ("""    android:orientation="horizontal"
    android:paddingTop="2dp"
    android:paddingBottom="2dp">""",
  """    android:orientation="horizontal">""", 1),
 ("""        android:id="@+id/tv_time"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:fontFamily="monospace\"""",
  """        android:id="@+id/tv_time"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:fontFamily="monospace"
        android:includeFontPadding="false\"""", 1),
 ("""        android:id="@+id/tv_cat"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="3dp\"""",
  """        android:id="@+id/tv_cat"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginStart="3dp"
        android:includeFontPadding="false\"""", 1),
 ("""        android:id="@+id/tv_msg"
        android:layout_width="0dp\"""",
  """        android:id="@+id/tv_msg"
        android:includeFontPadding="false"
        android:layout_width="0dp\"""", 1),
])

# ---------------- LogFragment：菜单入口改由应用右上角调用 ----------------
patch('app/src/main/java/io/github/huxc573/fishcoinhelper/LogFragment.java', [
 ("""        // 右上「⋮」：刷新 + 日志字号
        View more = view.findViewById(R.id.btn_log_more);""",
  """        // 「⋮」菜单（刷新 + 日志字号）挂在应用右上角，由 MainActivity 调 showMenu；
        // 卡片工具行里原来的那个按钮已撤掉（挨着主题图标容易被误触）
        View more = view.findViewById(R.id.btn_log_more);""", 1),
 ("""    /** 右上「⋮」菜单：刷新（回到最近 300 行）与日志字号小 / 中 / 大。 */
    private void showMenu(View anchor) {""",
  """    /**
     * 「⋮」菜单：刷新（回到最近 300 行）与日志字号小 / 中 / 大。
     *
     * <p>入口在应用标题栏右上角（MainActivity 的 btn_more），只在本页可见时可用。</p>
     */
    public void showMenu(View anchor) {""", 1),
])

# ---------------- MainActivity：右上角「⋮」在日志页打开日志菜单 ----------------
patch('app/src/main/java/io/github/huxc573/fishcoinhelper/MainActivity.java', [
 ("""        findViewById(R.id.btn_more).setOnClickListener(v ->
                Toast.makeText(this, R.string.more_todo, Toast.LENGTH_SHORT).show());""",
  """        findViewById(R.id.btn_more).setOnClickListener(v -> {
            // 日志页：右上角「⋮」就是日志菜单（刷新 / 字号）；其它页暂时只提示
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.page_container);
            if (f instanceof LogFragment) {
                ((LogFragment) f).showMenu(v);
            } else {
                Toast.makeText(this, R.string.more_todo, Toast.LENGTH_SHORT).show();
            }
        });""", 1),
 ("""        titleView.setText(titleFor(page));
        backButton.setVisibility(PAGE_HOME.equals(page) ? View.GONE : View.VISIBLE);""",
  """        titleView.setText(titleFor(page));
        backButton.setVisibility(PAGE_HOME.equals(page) ? View.GONE : View.VISIBLE);
        // 右上角「⋮」只有日志页有实际功能，其它页压暗表示「还没接入」
        View more = findViewById(R.id.btn_more);
        if (more != null) {
            more.setAlpha(PAGE_LOG.equals(page) ? 1f : 0.35f);
        }""", 1),
])
