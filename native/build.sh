#!/bin/sh
# 编译 native 加固库并清理构建痕迹。
# 用法: ./build.sh
set -e
cd "$(dirname "$0")"

P=/opt/tx/data/data/com.termux/files/usr
OUT=../app/src/main/jniLibs/arm64-v8a/libambercore.so

# 1. 生成加密字节码
python3 vmgen.py > amber_prog.h

# 2. 编译（strip 符号表，隐藏非 JNI 符号）
LD_LIBRARY_PATH=$P/lib $P/bin/clang \
    -O2 -fPIC -shared -fvisibility=hidden \
    -Wl,--gc-sections -Wl,-s \
    -o "$OUT" ambercore.c

# 3. 抹掉编译时留下的 rpath（Termux 路径），等长替换，不破坏 ELF 结构
python3 - "$OUT" <<'PY'
import sys
p = sys.argv[1]
d = open(p, 'rb').read()
needle = b"/opt/tx/data/data/com.termux/files/usr/bin/../../usr/lib"
i = d.find(needle)
if i >= 0:
    d = d.replace(needle, (b"/x/" + b"a" * (len(needle) - 3))[:len(needle)])
    open(p, 'wb').write(d)
    print("rpath neutralized")
PY

echo "built: $OUT"
ls -la "$OUT"
