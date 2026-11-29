package com.vetted.ir;

import android.hardware.ConsumerIrManager;
import java.util.ArrayList;
import java.util.List;

/** Pure-Java port of IrCore.kt (which mirrors src/ir-core.js 1:1). Zero deps. */
public final class IrCore {
    private IrCore() {}

    public static final class IrSignal {
        public final int freq;
        public final int[] pattern;
        public IrSignal(int freq, int[] pattern) { this.freq = freq; this.pattern = pattern; }
    }

    public interface SigMaker { IrSignal make(); }

    public static final class SweepItem {
        public final String name;
        public final SigMaker make;
        public SweepItem(String name, SigMaker make) { this.name = name; this.make = make; }
    }

    private static final int MIN_FREQ = 30000, MAX_FREQ = 60000, MAX_LEN = 2000, MAX_DUR = 2000000;
    private static int u8(int n) { return n & 0xFF; }
    private static int u16(int n) { return n & 0xFFFF; }

    public static IrSignal encodeNec(int addr8, int cmd8) {
        int a = u8(addr8), c = u8(cmd8);
        ArrayList<Integer> pat = new ArrayList<>(67);
        pat.add(9000); pat.add(4500);
        int[] src = {a, u8(~a), c, u8(~c)};
        for (int b : src) for (int i = 0; i < 8; i++) { pat.add(560); pat.add(((b >> i) & 1) == 1 ? 1690 : 560); }
        pat.add(560);
        return new IrSignal(38000, toArr(pat));
    }

    public static IrSignal encodeNecExt(int addr16, int cmd8) {
        int a = u16(addr16), c = u8(cmd8);
        ArrayList<Integer> pat = new ArrayList<>(67);
        pat.add(9000); pat.add(4500);
        int[] src = {a & 0xFF, (a >> 8) & 0xFF, c, u8(~c)};
        for (int b : src) for (int i = 0; i < 8; i++) { pat.add(560); pat.add(((b >> i) & 1) == 1 ? 1690 : 560); }
        pat.add(560);
        return new IrSignal(38000, toArr(pat));
    }

    public static IrSignal encodeSamsung32(int custom8, int cmd8) {
        int cu = u8(custom8), c = u8(cmd8);
        ArrayList<Integer> pat = new ArrayList<>(67);
        pat.add(4500); pat.add(4500);
        int[] src = {cu, u8(~cu), c, u8(~c)};
        for (int b : src) for (int i = 0; i < 8; i++) { pat.add(500); pat.add(((b >> i) & 1) == 1 ? 1560 : 520); }
        pat.add(500);
        return new IrSignal(38000, toArr(pat));
    }

    public static IrSignal encodeLg(int cmd8) { return encodeNec(0x04, cmd8); }

    public static IrSignal encodeSony(int data, int bits) {
        int n = Math.min(20, Math.max(12, bits));
        ArrayList<Integer> pat = new ArrayList<>(2 + n * 2);
        pat.add(2400); pat.add(600);
        for (int i = 0; i < n; i++) { pat.add(((data >> i) & 1) == 1 ? 1200 : 600); pat.add(600); }
        return new IrSignal(40000, toArr(pat));
    }

    public static IrSignal encodeSonyTV(int cmd7, int addr5) {
        return encodeSony((cmd7 & 0x7F) | ((addr5 & 0x1F) << 7), 12);
    }

    public static IrSignal encodePanasonic48(int vendor16, long data32) {
        int v = u16(vendor16), nv = u16(~v);
        ArrayList<Integer> pat = new ArrayList<>(99);
        pat.add(3488); pat.add(1734);
        for (int i = 0; i < 16; i++) { pat.add(434); pat.add(((v >> i) & 1) == 1 ? 1275 : 433); }
        for (int i = 0; i < 16; i++) { pat.add(434); pat.add(((nv >> i) & 1) == 1 ? 1275 : 433); }
        for (int i = 0; i < 32; i++) { pat.add(434); pat.add((((data32 >> i) & 1L) == 1L) ? 1275 : 433); }
        pat.add(434);
        return new IrSignal(37000, toArr(pat));
    }

    public static IrSignal encodeRc5(int addr5, int cmd6) {
        int a = addr5 & 0x1F, c = cmd6 & 0x3F;
        int[] bits = {1, 1, (a >> 4) & 1, (a >> 3) & 1, (a >> 2) & 1, (a >> 1) & 1, a & 1,
                      (c >> 5) & 1, (c >> 4) & 1, (c >> 3) & 1, (c >> 2) & 1, (c >> 1) & 1, c & 1, 0};
        return manchester(bits, 889, 36000, true);
    }

    public static IrSignal encodeRc6(int addr8, int cmd8) {
        int a = u8(addr8), c = u8(cmd8);
        ArrayList<Integer> bits = new ArrayList<>(20);
        bits.add(1); bits.add(0); bits.add(0); bits.add(0);
        for (int i = 7; i >= 0; i--) bits.add((a >> i) & 1);
        for (int i = 7; i >= 0; i--) bits.add((c >> i) & 1);
        ArrayList<Integer> pat = new ArrayList<>(45);
        pat.add(2666); pat.add(1333);
        appendManchester(pat, bits, 444);
        pat.add(2000);
        return new IrSignal(36000, toArr(pat));
    }

    private static IrSignal manchester(int[] bits, int half, int freq, boolean skipLeadingSpace) {
        ArrayList<Integer> levels = new ArrayList<>(bits.length * 2);
        for (int b : bits) { if (b == 1) { levels.add(0); levels.add(1); } else { levels.add(1); levels.add(0); } }
        int s = (skipLeadingSpace && levels.get(0) == 0) ? 1 : 0;
        ArrayList<Integer> pat = new ArrayList<>(levels.size());
        int cur = levels.get(s), cnt = 1;
        for (int i = s + 1; i < levels.size(); i++) {
            if (levels.get(i) == cur) cnt++;
            else { pat.add(cnt * half); cur = levels.get(i); cnt = 1; }
        }
        pat.add(cnt * half);
        return new IrSignal(freq, toArr(pat));
    }

    private static void appendManchester(ArrayList<Integer> pat, ArrayList<Integer> bits, int half) {
        ArrayList<Integer> levels = new ArrayList<>(bits.size() * 2);
        for (int b : bits) { if (b == 1) { levels.add(0); levels.add(1); } else { levels.add(1); levels.add(0); } }
        int cur = levels.get(0), cnt = 1;
        for (int i = 1; i < levels.size(); i++) {
            if (levels.get(i) == cur) cnt++;
            else { pat.add(cnt * half); cur = levels.get(i); cnt = 1; }
        }
        pat.add(cnt * half);
    }

    public static IrSignal buildGreeLike(boolean power, int mode, int temp, int fan) {
        int t = Math.min(30, Math.max(16, temp));
        int m = mode & 3, f = fan & 3;
        ArrayList<Integer> pat = new ArrayList<>(115);
        pat.add(9000); pat.add(4500);
        int b0 = 0x50 | (power ? 0x08 : 0x00);
        int b1 = ((m & 3) << 6) | ((t - 16) & 0x0F);
        int b2 = (f & 3) << 4;
        int[] bytes = {b0, b1, b2, (b0 + b1 + b2) & 0x0F, 0x20, 0x00, 0x00};
        for (int b : bytes) for (int i = 0; i < 8; i++) { pat.add(620); pat.add(((b >> i) & 1) == 1 ? 1600 : 540); }
        pat.add(620);
        return new IrSignal(38000, toArr(pat));
    }

    public static IrSignal buildMideaLike(boolean power, int mode, int temp, int fan) {
        int t = Math.min(30, Math.max(17, temp));
        ArrayList<Integer> pat = new ArrayList<>(99);
        pat.add(4420); pat.add(4420);
        int b0 = power ? 0xB2 : 0xB3;
        int b1 = ((mode & 7) << 5) | ((t - 17) & 0x1F);
        int b2 = (fan & 3) << 6;
        int[] bytes = {b0, b1, b2, u8(~b0), u8(~b1), u8(~b2)};
        for (int b : bytes) for (int i = 0; i < 8; i++) { pat.add(540); pat.add(((b >> i) & 1) == 1 ? 1620 : 540); }
        pat.add(540);
        return new IrSignal(38000, toArr(pat));
    }

    public static boolean isValid(int freq, int[] pattern) {
        if (freq < MIN_FREQ || freq > MAX_FREQ) return false;
        if (pattern == null || pattern.length < 2 || pattern.length > MAX_LEN) return false;
        for (int v : pattern) if (v <= 0 || v > MAX_DUR) return false;
        return true;
    }

    public static boolean isAllowed(int freq, int[] pattern, ConsumerIrManager.CarrierFrequencyRange[] ranges) {
        if (!isValid(freq, pattern)) return false;
        if (ranges == null || ranges.length == 0) return true;
        for (ConsumerIrManager.CarrierFrequencyRange r : ranges)
            if (freq >= r.getMinFrequency() && freq <= r.getMaxFrequency()) return true;
        return false;
    }

    /** Order MUST match JS IrCore.getEmergencySweep() 1:1 (25 entries). */
    public static List<SweepItem> getEmergencySweep() {
        List<SweepItem> s = new ArrayList<>(25);
        s.add(new SweepItem("TV Samsung PWR", () -> encodeSamsung32(7, 2)));
        s.add(new SweepItem("TV LG PWR", () -> encodeNec(0x04, 8)));
        s.add(new SweepItem("TV TCL/Hisense/Skyworth PWR", () -> encodeNec(0x00, 69)));
        s.add(new SweepItem("TV TCL-alt PWR", () -> encodeNec(0x02, 69)));
        s.add(new SweepItem("TV Sharp/Toshiba PWR", () -> encodeNec(0x01, 69)));
        s.add(new SweepItem("TV Xiaomi PWR", () -> encodeNecExt(12554, 69)));
        s.add(new SweepItem("TV Sony PWR", () -> encodeSonyTV(21, 1)));
        s.add(new SweepItem("TV Panasonic PWR", () -> encodePanasonic48(10705, 2164260864L)));
        s.add(new SweepItem("TV Philips RC5 PWR", () -> encodeRc5(0, 12)));
        s.add(new SweepItem("TV Philips RC6 PWR", () -> encodeRc6(0, 12)));
        s.add(new SweepItem("TV Haier PWR", () -> encodeNec(0x04, 69)));
        s.add(new SweepItem("BOX Mi/STB PWR", () -> encodeNec(0x00, 69)));
        s.add(new SweepItem("BOX DVB PWR", () -> encodeNec(0x01, 69)));
        s.add(new SweepItem("FAN generic PWR", () -> encodeNec(0x00, 69)));
        s.add(new SweepItem("FAN Midea PWR", () -> encodeNec(0x05, 69)));
        s.add(new SweepItem("LIGHT generic TOGGLE", () -> encodeNec(0x06, 69)));
        s.add(new SweepItem("DVD generic PWR", () -> encodeNec(0x03, 69)));
        s.add(new SweepItem("PROJECTOR generic PWR", () -> encodeNec(0x06, 69)));
        s.add(new SweepItem("AC Gree OFF", () -> buildGreeLike(false, 1, 26, 0)));
        s.add(new SweepItem("AC Midea OFF", () -> buildMideaLike(false, 1, 26, 0)));
        s.add(new SweepItem("AC Haier PWR", () -> encodeNec(29, 102)));
        s.add(new SweepItem("AC Daikin PWR", () -> encodeNec(11, 102)));
        s.add(new SweepItem("AC generic NEC OFF", () -> encodeNec(0x00, 69)));
        s.add(new SweepItem("AC Gree ON 26C", () -> buildGreeLike(true, 1, 26, 0)));
        s.add(new SweepItem("AC Midea ON 26C", () -> buildMideaLike(true, 1, 26, 0)));
        return s;
    }

    private static int[] toArr(ArrayList<Integer> l) {
        int[] a = new int[l.size()];
        for (int i = 0; i < a.length; i++) a[i] = l.get(i);
        return a;
    }
}
