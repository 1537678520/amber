#!/usr/bin/env python3
"""
用自己生成的签名证书刷新原生库里的指纹，否则自编译的包会被判定为"被篡改"。

用法：
    keytool -exportcert -alias <你的别名> -keystore <你的.jks> -storepass <密码> -file cert.der
    sha256sum cert.der            # 得到 64 位 hex
    python3 native/setsig.py <上面那串hex>

然后重新编译 native（见 native/build.sh）。
"""
import re
import sys
from pathlib import Path

if len(sys.argv) != 2 or len(sys.argv[1]) != 64:
    print("需要一个 64 位十六进制 SHA-256", file=sys.stderr)
    sys.exit(1)

h = sys.argv[1].lower()
vals = ", ".join("0x" + h[i:i + 2] for i in range(0, 64, 2))

p = Path(__file__).with_name("ambercore.c")
src = p.read_text()
new = "static const unsigned char EXPECT_SIG[32] = {\n    " + vals + "\n};"
src2, n = re.subn(
    r"static const unsigned char EXPECT_SIG\[32\] = \{[^}]*\};", new, src, flags=re.S
)
if n == 0:
    print("没找到 EXPECT_SIG 数组", file=sys.stderr)
    sys.exit(1)
p.write_text(src2)
print("已更新指纹：", h)
