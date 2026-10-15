# -*- coding: utf-8 -*-
base = 'app/src/main/java/io/github/huxc573/fishcoinhelper/'


def patch(path, pairs):
    s = open(path, encoding='utf-8').read()
    for old, new, cnt in pairs:
        got = s.count(old)
        assert got == cnt, (path, got, old[:80])
        s = s.replace(old, new, cnt)
    open(path, 'w', encoding='utf-8').write(s)
    print('patched', path, len(s))


patch(base + 'TaskRunner.java', [
 # 1) 解析格式与显示格式分开：闲鱼明细的时间是 yyyy-MM-dd HH:mm:ss，解析必须用原格式
 ("""    private static final SimpleDateFormat TIME_FMT =
            new SimpleDateFormat("yy-MM-dd HH:mm:ss", Locale.US);""",
  """    /** 闲鱼明细里的时间就是 {@code yyyy-MM-dd HH:mm:ss}：解析必须用这个格式，别为了显示好看改它。 */
    private static final SimpleDateFormat TIME_FMT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    /** 界面与日志里的时间统一写成 YY-MM-DD HH:mm:ss（用户规范）。 */
    private static final SimpleDateFormat OUT_FMT =
            new SimpleDateFormat("yy-MM-dd HH:mm:ss", Locale.US);""", 1),
 ("""                + (SNAP.detailFromTs == 0 ? "未知" : TIME_FMT.format(new Date(SNAP.detailFromTs))));""",
  """                + (SNAP.detailFromTs == 0 ? "未知" : OUT_FMT.format(new Date(SNAP.detailFromTs))));""", 1),
 # 2) RunStat 记住本轮到账
 ("""        /** 本轮实际做掉的任务条目：按 deliveryId 去重，「上报 + 领奖」不会把同一项算两次。 */""",
  """        /** 本轮实际到账，收尾时算好（-1 = 还没算）。 */
        long gain = -1;
        /** 本轮实际做掉的任务条目：按 deliveryId 去重，「上报 + 领奖」不会把同一项算两次。 */""", 1),
 # 3) summary 收尾时算本轮到账
 ("""    private static void summary() {
        RunStat st = sStat;
        long ms = System.currentTimeMillis() - st.t0;""",
  """    private static void summary() {
        RunStat st = sStat;
        // 先把「本轮实际到账」算出来再出摘要：账本要等下一次同步才回填，
        // 闲鱼明细里这笔到账是即时的，所以两个口径取较大者。
        st.gain = Math.max(0, Math.max(roundGain(st.t0), roundGainFromDetails(st.t0)));
        long ms = System.currentTimeMillis() - st.t0;""", 1),
 # 4) lastSummary 用算好的值
 ("""        return (st.manual ? "手动执行" : "自动执行") + "：" + st.done.size() + " 项"
                + "，+" + Math.max(0, roundGain(st.t0)) + "，共" + secText(st.t0);""",
  """        long gain = st.gain >= 0 ? st.gain : roundGain(st.t0);
        return (st.manual ? "手动执行" : "自动执行") + "：" + st.done.size() + " 项"
                + "，+" + Math.max(0, gain) + "，共" + secText(st.t0);""", 1),
 # 5) 明细口径的本轮到账
 ("""    /** 从 t0 到现在这一轮实际到账；同一天里两种记账口径只算一次（见 aggByDay）。 */""",
  """    /**
     * 本轮实际到账（闲鱼明细口径）：明细里落在本轮时间窗内的到账合计。
     *
     * <p>余额要等一会儿才反映刚领的奖励，明细是即时的——所以收尾这一次读明细比读余额准。
     * 读不到就返回 0，让 {@link #roundGain} 的账本口径兜底。</p>
     */
    private static long roundGainFromDetails(long t0) {
        try {
            MtopClient.State st = readState();
            if (st == null) {
                return 0;
            }
            JSONObject r = invoke(API_COIN_DETAIL, "1.0",
                    "{\\"playId\\":4,\\"pageNo\\":1,\\"pageSize\\":200}", st);
            String body = r == null ? null : bodyOf(r);
            JSONObject d = body == null ? null : dataOf(body);
            JSONArray arr = d == null ? null : d.optJSONArray("userScoreDetailDOList");
            if (arr == null) {
                return 0;
            }
            long sum = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                long score = o.optLong("score", 0);
                long ts = parseTime(o.optString("time", ""));
                if (score > 0 && ts >= t0) {
                    sum += score;
                }
            }
            return sum;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 从 t0 到现在这一轮实际到账；同一天里两种记账口径只算一次（见 aggByDay）。 */""", 1),
])
