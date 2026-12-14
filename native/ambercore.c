/*
 * ambercore — 琥珀的原生加固层
 *
 * 职责：
 *   1. 指令集虚拟化：高危命令不是字符串常量，而是由下面的微型 VM 解释一段
 *      加密字节码后拼出来的。静态分析只能看到 2~4 字节的加密碎片。
 *   2. 完整性：用原生 SHA-256 计算包体摘要，避免 Java 层被 hook 后换掉校验逻辑。
 */

#include <stdint.h>
#include <string.h>
#include <stdio.h>

#include "amber_prog.h"

#ifdef AMBER_TEST
/* 主机自测：不需要 JNI 头文件 */
#else
#include <jni.h>
#endif

#define MAX_ARGS 4
#define MAX_OUT  1024

/* ---------------- 微型 VM ---------------- */

static unsigned char vdec(unsigned char b, int idx, int i) {
    unsigned char k = (unsigned char)((VK[(idx * 7 + i) % 16] + idx * 31 + i * 13) & 0xFF);
    return (unsigned char)(b ^ k);
}

/*
 * 字节码格式：
 *   0x01..0x7F  取第 (op-1) 个加密碎片，解密后追加
 *   0x81..0x8F  追加第 (op & 0x0F) 个运行时参数
 *   0x00        结束
 */
static int vm_exec(const unsigned char *prog, const char **args, int argc,
                   char *out, size_t cap) {
    size_t len = 0;
    const unsigned char *pc = prog;

    while (*pc) {
        unsigned char op = *pc++;
        const char *src = NULL;
        size_t n = 0;
        char tmp[64];

        if (op & 0x80) {
            int slot = op & 0x0F;
            if (slot >= argc || slot >= MAX_ARGS) return 0;
            src = args[slot];
            if (!src) return 0;
            n = strlen(src);
        } else {
            int idx = op - 1;
            if (idx < 0 || idx >= CHUNK_COUNT) return 0;
            int clen = CHUNK_LEN[idx];
            if (clen <= 0 || clen > (int)sizeof(tmp)) return 0;
            for (int i = 0; i < clen; i++) {
                tmp[i] = (char)vdec(CHUNKS[idx][i], idx, i);
            }
            src = tmp;
            n = (size_t)clen;
        }

        if (len + n + 1 > cap) return 0;
        memcpy(out + len, src, n);
        len += n;
    }

    out[len] = 0;
    return 1;
}

static const unsigned char *pick(const char *op) {
    /* 用两个字节的操作码匹配，避免在 .rodata 里留下明文操作名 */
    size_t n = strlen(op);
    if (n != 2) return NULL;
    if (op[0]=='f' && op[1]=='c') return PROG_FREEZE;
    if (op[0]=='e' && op[1]=='c') return PROG_ENABLE;
    if (op[0]=='r' && op[1]=='c') return PROG_REVOKE;
    if (op[0]=='s' && op[1]=='c') return PROG_STOP;
    if (op[0]=='k' && op[1]=='c') return PROG_KILL;
    if (op[0]=='t' && op[1]=='c') return PROG_TRIM;
    if (op[0]=='a' && op[1]=='c') return PROG_APPOPS;
    if (op[0]=='c' && op[1]=='c') return PROG_CLEAR;
    if (op[0]=='g' && op[1]=='c') return PROG_APPGET;
    if (op[0]=='l' && op[1]=='g') return PROG_LOGCAT;
    if (op[0]=='s' && op[1]=='g') return PROG_SETTING;
    if (op[0]=='s' && op[1]=='b') return PROG_STANDBY;
    if (op[0]=='s' && op[1]=='p') return PROG_SUSPEND;
    if (op[0]=='u' && op[1]=='p') return PROG_UNSUSPEND;
    if (op[0]=='p' && op[1]=='s') return PROG_PS;
    if (op[0]=='t' && op[1]=='f') return PROG_DUMPSYS_TOPFULL;
    return NULL;
}

#ifndef AMBER_TEST
JNIEXPORT jstring JNICALL
Java_dev_amber_control_core_Guard_dispatch(JNIEnv *env, jobject thiz,
                                           jstring op, jobjectArray args) {
    (void)thiz;
    if (!op) return NULL;

    const char *opc = (*env)->GetStringUTFChars(env, op, NULL);
    if (!opc) return NULL;

    const unsigned char *prog = pick(opc);
    (*env)->ReleaseStringUTFChars(env, op, opc);
    if (!prog) return NULL;

    const char *argv[MAX_ARGS];
    int argc = 0;
    memset(argv, 0, sizeof(argv));

    if (args) {
        jsize n = (*env)->GetArrayLength(env, args);
        for (jsize i = 0; i < n && argc < MAX_ARGS; i++) {
            jstring s = (jstring)(*env)->GetObjectArrayElement(env, args, i);
            if (!s) continue;
            argv[argc++] = (*env)->GetStringUTFChars(env, s, NULL);
            (*env)->DeleteLocalRef(env, s);
        }
    }

    char out[MAX_OUT];
    out[0] = 0;
    int ok = vm_exec(prog, argv, argc, out, sizeof(out));

    /* 释放字符串 */
    if (args) {
        jsize n = (*env)->GetArrayLength(env, args);
        for (jsize i = 0, k = 0; i < n && k < argc; i++) {
            jstring s = (jstring)(*env)->GetObjectArrayElement(env, args, i);
            if (!s) continue;
            (*env)->ReleaseStringUTFChars(env, s, argv[k++]);
            (*env)->DeleteLocalRef(env, s);
        }
    }

    if (!ok) return NULL;
    return (*env)->NewStringUTF(env, out);
}

/* ---------------- SHA-256 ---------------- */
static const uint32_t K[64] = {
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1,
    0x923f82a4, 0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3,
    0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174, 0xe49b69c1, 0xefbe4786,
    0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147,
    0x06ca6351, 0x14292967, 0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
    0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b,
    0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a,
    0x5b9cca4f, 0x682e6ff3, 0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208,
    0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
};

#define ROTR(x, n) (((x) >> (n)) | ((x) << (32 - (n))))

typedef struct { uint32_t h[8]; uint64_t len; unsigned char buf[64]; size_t n; } sha_ctx;

static void sha_init(sha_ctx *c) {
    c->h[0] = 0x6a09e667; c->h[1] = 0xbb67ae85;
    c->h[2] = 0x3c6ef372; c->h[3] = 0xa54ff53a;
    c->h[4] = 0x510e527f; c->h[5] = 0x9b05688c;
    c->h[6] = 0x1f83d9ab; c->h[7] = 0x5be0cd19;
    c->len = 0; c->n = 0;
}

static void sha_block(sha_ctx *c, const unsigned char *p) {
    uint32_t w[64];
    for (int i = 0; i < 16; i++) {
        w[i] = ((uint32_t)p[i * 4] << 24) | ((uint32_t)p[i * 4 + 1] << 16) |
               ((uint32_t)p[i * 4 + 2] << 8) | (uint32_t)p[i * 4 + 3];
    }
    for (int i = 16; i < 64; i++) {
        uint32_t s0 = ROTR(w[i - 15], 7) ^ ROTR(w[i - 15], 18) ^ (w[i - 15] >> 3);
        uint32_t s1 = ROTR(w[i - 2], 17) ^ ROTR(w[i - 2], 19) ^ (w[i - 2] >> 10);
        w[i] = w[i - 16] + s0 + w[i - 7] + s1;
    }

    uint32_t a = c->h[0], b = c->h[1], cc = c->h[2], d = c->h[3];
    uint32_t e = c->h[4], f = c->h[5], g = c->h[6], hh = c->h[7];

    for (int i = 0; i < 64; i++) {
        uint32_t S1 = ROTR(e, 6) ^ ROTR(e, 11) ^ ROTR(e, 25);
        uint32_t ch = (e & f) ^ ((~e) & g);
        uint32_t t1 = hh + S1 + ch + K[i] + w[i];
        uint32_t S0 = ROTR(a, 2) ^ ROTR(a, 13) ^ ROTR(a, 22);
        uint32_t mj = (a & b) ^ (a & cc) ^ (b & cc);
        uint32_t t2 = S0 + mj;
        hh = g; g = f; f = e; e = d + t1;
        d = cc; cc = b; b = a; a = t1 + t2;
    }

    c->h[0] += a; c->h[1] += b; c->h[2] += cc; c->h[3] += d;
    c->h[4] += e; c->h[5] += f; c->h[6] += g; c->h[7] += hh;
}

static void sha_update(sha_ctx *c, const unsigned char *p, size_t n) {
    c->len += n;
    while (n > 0) {
        size_t take = 64 - c->n;
        if (take > n) take = n;
        memcpy(c->buf + c->n, p, take);
        c->n += take; p += take; n -= take;
        if (c->n == 64) { sha_block(c, c->buf); c->n = 0; }
    }
}

static void sha_final(sha_ctx *c, unsigned char out[32]) {
    uint64_t bits = c->len * 8;
    unsigned char pad = 0x80;
    sha_update(c, &pad, 1);
    unsigned char z = 0;
    while (c->n != 56) sha_update(c, &z, 1);
    unsigned char lb[8];
    for (int i = 0; i < 8; i++) lb[i] = (unsigned char)(bits >> (56 - i * 8));
    sha_update(c, lb, 8);
    for (int i = 0; i < 8; i++) {
        out[i * 4] = (unsigned char)(c->h[i] >> 24);
        out[i * 4 + 1] = (unsigned char)(c->h[i] >> 16);
        out[i * 4 + 2] = (unsigned char)(c->h[i] >> 8);
        out[i * 4 + 3] = (unsigned char)(c->h[i]);
    }
}

JNIEXPORT jstring JNICALL
Java_dev_amber_control_core_Guard_digest(JNIEnv *env, jobject thiz, jstring path) {
    (void)thiz;
    if (!path) return NULL;
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    if (!p) return NULL;

    FILE *f = fopen(p, "rb");
    (*env)->ReleaseStringUTFChars(env, path, p);
    if (!f) return NULL;

    sha_ctx c;
    sha_init(&c);
    unsigned char buf[8192];
    size_t n;
    while ((n = fread(buf, 1, sizeof(buf), f)) > 0) sha_update(&c, buf, n);
    fclose(f);

    unsigned char d[32];
    sha_final(&c, d);

    char hex[65];
    for (int i = 0; i < 32; i++) sprintf(hex + i * 2, "%02x", d[i]);
    hex[64] = 0;
    return (*env)->NewStringUTF(env, hex);
}

/* ---------------- 签名自校验 ----------------
 * 官方签名证书 DER 的 SHA-256，直接烧在代码段里。
 * DEX 中没有这个常量，改 Java 代码改不掉这个判断。
 */
static const unsigned char EXPECT_SIG[32] = {
    0xbb, 0x8e, 0xdf, 0xdb, 0xef, 0x06, 0x5f, 0xfc,
    0xe0, 0x58, 0x5e, 0x35, 0x98, 0xc2, 0xa8, 0x13,
    0x8a, 0xc4, 0x1b, 0x73, 0x46, 0x48, 0x51, 0xe0,
    0xa2, 0xe7, 0x7a, 0xd8, 0x91, 0x0f, 0x71, 0xe9
};

static unsigned char hexval(unsigned char c, unsigned int *bad) {
    if (c >= '0' && c <= '9') return (unsigned char)(c - '0');
    if (c >= 'a' && c <= 'f') return (unsigned char)(c - 'a' + 10);
    if (c >= 'A' && c <= 'F') return (unsigned char)(c - 'A' + 10);
    *bad = 1u;
    return 0;
}

JNIEXPORT jint JNICALL
Java_dev_amber_control_core_Guard_checkSign(JNIEnv *env, jobject thiz, jstring hex) {
    (void)thiz;
    if (!hex) return 0;

    const char *s = (*env)->GetStringUTFChars(env, hex, NULL);
    if (!s) return 0;

    size_t n = strlen(s);
    unsigned int diff = (n == 64) ? 0u : 1u;

    for (int i = 0; i < 32 && (i * 2 + 1) < (int)n; i++) {
        unsigned char v = (unsigned char)((hexval((unsigned char)s[i * 2], &diff) << 4) |
                                          hexval((unsigned char)s[i * 2 + 1], &diff));
        diff |= (unsigned int)(v ^ EXPECT_SIG[i]);
    }

    (*env)->ReleaseStringUTFChars(env, hex, s);
    return (diff == 0u) ? 1 : 0;
}

#endif /* AMBER_TEST */

/* ---------------- 主机侧自测 ----------------
 * 用 `cc -DAMBER_TEST -o t ambercore.c` 编译即可在 PC 上验证 VM 是否正确。
 */
#ifdef AMBER_TEST
#include <stdio.h>
int main(void) {
    const char *args1[] = {"com.example.app"};
    const char *args2[] = {"com.example.app", "android.permission.CAMERA"};
    const char *args3[] = {"com.example.app", "RUN_IN_BACKGROUND", "ignore"};
    char out[512];

    if (!vm_exec(PROG_FREEZE, args1, 1, out, sizeof(out))) { printf("freeze FAIL\n"); return 1; }
    printf("freeze : %s\n", out);
    if (!vm_exec(PROG_ENABLE, args1, 1, out, sizeof(out))) { printf("enable FAIL\n"); return 1; }
    printf("enable : %s\n", out);
    if (!vm_exec(PROG_REVOKE, args2, 2, out, sizeof(out))) { printf("revoke FAIL\n"); return 1; }
    printf("revoke : %s\n", out);
    if (!vm_exec(PROG_KILL, NULL, 0, out, sizeof(out))) { printf("kill FAIL\n"); return 1; }
    printf("kill   : %s\n", out);
    if (!vm_exec(PROG_TRIM, NULL, 0, out, sizeof(out))) { printf("trim FAIL\n"); return 1; }
    printf("trim   : %s\n", out);
    if (!vm_exec(PROG_APPOPS, args3, 3, out, sizeof(out))) { printf("appops FAIL\n"); return 1; }
    printf("appops : %s\n", out);
    return 0;
}
#endif
