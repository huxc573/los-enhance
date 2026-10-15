import io

p = '/workspace/l3/mod/src/io/github/huxc573/losenhance/FolderBg.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    n = s.count(old)
    assert n == 1, ('count=%d for %r' % (n, old[:80]))
    s = s.replace(old, new)


# forceTransparent：去掉多出来的一层括号（原来有两层 for）
rep(r'''                }
                } else if (val instanceof android.graphics.Paint) {
                    android.graphics.Paint p = (android.graphics.Paint) val;
                    int cur = p.getColor();
                    int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                    if (cur != target) {
                        p.setColor(target);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }''',
    r'''            } else if (val instanceof android.graphics.Paint) {
                android.graphics.Paint p = (android.graphics.Paint) val;
                int cur = p.getColor();
                int target = want >= 255 ? cur : (cur & 0x00FFFFFF);
                if (cur != target) {
                    p.setColor(target);
                    changed = true;
                }
            }
        }
        return changed;
    }''')

# handlePreviewBg：去掉多出来的一层括号
rep(r'''                        info.append(" paint.").append(f.getName()).append("->a")
                                .append(p.getAlpha());
                    }
                }
            }
        }
        if (pb instanceof View) {''',
    r'''                    info.append(" paint.").append(f.getName()).append("->a")
                            .append(p.getAlpha());
                }
            }
        }
        if (pb instanceof View) {''')

io.open(p, 'w', encoding='utf-8').write(s)
print('FolderBg.java fixed')
