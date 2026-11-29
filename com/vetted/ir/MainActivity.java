package com.vetted.ir;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Java port of MainActivity.kt minus the audio-jack learn path.
 *  full version lives in the Gradle project). Built-in IR blaster path is complete:
 *  category/brand picker, POWER/VOL/CH, auto-sweep, saved device, history, settings. */
public class MainActivity extends Activity {
    private ConsumerIrManager ir;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean sweeping = false;
    private int sweepIdx = 0;
    private long sweepDelay = 1300L;
    private boolean keepOn = true;
    private String lastName = "";
    private IrCore.IrSignal lastSig = null;
    private SharedPreferences prefs;
    private TextView sweepStatus, savedLabel, historyView;
    private Button stopBtn;
    private Spinner catSpin, brandSpin;
    private final ArrayList<String> history = new ArrayList<>();
    private final String[] cats = {"TV", "Box", "AC", "Fan/Light", "DVD/Projector"};

    private String[] brandsFor(String cat) {
        switch (cat) {
            case "TV": return new String[]{"Samsung", "LG", "TCL clone", "TCL (new)", "Xiaomi", "Sony", "Panasonic", "Philips", "Sharp", "Haier"};
            case "Box": return new String[]{"Mi/STB", "DVB-T2"};
            case "AC": return new String[]{"Gree", "Midea", "Haier", "Daikin", "AUX"};
            case "Fan/Light": return new String[]{"Generic", "Midea"};
            default: return new String[]{"DVD", "Projector", "Soundbar"};
        }
    }

    // Full button tables below are from captured real remotes (Flipper-IRDB,
    // github.com/Lucaslhm/Flipper-IRDB): Samsung B59-01301A + Samsung_TV_Full,
    // LG AKB75375608 + LG 4K, Sony Bravia SIRC, Philips RC6, TCL 32S327 NECext.
    // Sony digits + Philips RC6 digits follow the protocol standards (SIRC cmds
    // 0-8,9 = digits 1-9,0; RC6 cmds 0-9 = digits 0-9). Actions with no known
    // code return null and the UI toasts "No code" instead of guessing.
    private IrCore.IrSignal s(int cmd) { return IrCore.encodeSamsung32(7, cmd); }
    private IrCore.IrSignal n(int cmd) { return IrCore.encodeNec(0x04, cmd); }

    private IrCore.IrSignal samsung(String a, boolean digit) {
        if (digit) {
            switch (a) {
                case "1": return s(4); case "2": return s(5); case "3": return s(6);
                case "4": return s(8); case "5": return s(9); case "6": return s(10);
                case "7": return s(12); case "8": return s(13); case "9": return s(14);
                default: return s(17); // "0"
            }
        }
        switch (a) {
            case "POWER": return s(2);
            case "VOL_UP": return s(7); case "VOL_DOWN": return s(11);
            case "CH_UP": return s(18); case "CH_DOWN": return s(16);
            case "MUTE": return s(32); // 0x20: kept, verified working on user's set (newer sets use 0x0F)
            case "UP": return s(96); case "DOWN": return s(97);
            case "LEFT": return s(101); case "RIGHT": return s(98); case "OK": return s(104);
            case "INPUT": return s(1); case "EXIT": return s(45); case "BACK": return s(88);
            case "HOME": return s(121); case "GUIDE": return s(79);
            case "PLAY": return s(71); case "PAUSE": return s(74);
            case "REW": return s(69); case "FF": return s(72);
            case "LAST": return s(19);
            case "HDMI1": return s(233); case "HDMI2": return s(190);
            case "HDMI3": return s(194); case "HDMI4": return s(197);
            default: return null;
        }
    }

    private IrCore.IrSignal lg(String a, boolean digit) {
        if (digit) { int d = a.charAt(0) - '0'; return n(d == 0 ? 0x10 : 0x10 + d); }
        switch (a) {
            case "POWER": return n(8);
            case "VOL_UP": return n(2); case "VOL_DOWN": return n(3);
            case "CH_UP": return n(0); case "CH_DOWN": return n(1); case "MUTE": return n(9);
            case "UP": return n(64); case "DOWN": return n(65);
            case "LEFT": return n(7); case "RIGHT": return n(6); case "OK": return n(68);
            case "INPUT": return n(11); case "MENU": return n(67); case "EXIT": return n(91);
            case "BACK": return n(40); case "HOME": return n(124);
            case "GUIDE": return n(171); case "INFO": return n(170);
            case "PLAY": return n(176); case "PAUSE": return n(186); case "STOP": return n(177);
            case "REW": return n(143); case "FF": return n(142); case "REC": return n(189);
            case "RED": return n(114); case "GREEN": return n(113);
            case "YELLOW": return n(99); case "BLUE": return n(97);
            case "LAST": return n(83);
            default: return null;
        }
    }

    private IrCore.IrSignal sony(String a, boolean digit) {
        if (digit) { int d = a.charAt(0) - '0'; return IrCore.encodeSonyTV(d == 0 ? 9 : d - 1, 1); }
        switch (a) {
            case "POWER": return IrCore.encodeSonyTV(21, 1);
            case "VOL_UP": return IrCore.encodeSonyTV(18, 1);
            case "VOL_DOWN": return IrCore.encodeSonyTV(19, 1);
            case "CH_UP": return IrCore.encodeSonyTV(16, 1);
            case "CH_DOWN": return IrCore.encodeSonyTV(17, 1);
            case "MUTE": return IrCore.encodeSonyTV(20, 1);
            case "UP": return IrCore.encodeSonyTV(116, 1); case "DOWN": return IrCore.encodeSonyTV(117, 1);
            case "LEFT": return IrCore.encodeSonyTV(52, 1); case "RIGHT": return IrCore.encodeSonyTV(51, 1);
            case "OK": return IrCore.encodeSonyTV(101, 1);
            case "INPUT": return IrCore.encodeSonyTV(37, 1); case "HOME": return IrCore.encodeSonyTV(96, 1);
            default: return null;
        }
    }

    private IrCore.IrSignal philips(String a, boolean digit) {
        if (digit) return IrCore.encodeRc6(0, a.charAt(0) - '0');
        switch (a) {
            case "POWER": return IrCore.encodeRc6(0, 12);
            case "VOL_UP": return IrCore.encodeRc6(0, 16); case "VOL_DOWN": return IrCore.encodeRc6(0, 17);
            case "MUTE": return IrCore.encodeRc6(0, 13);
            case "UP": return IrCore.encodeRc6(0, 88); case "DOWN": return IrCore.encodeRc6(0, 89);
            case "LEFT": return IrCore.encodeRc6(0, 90); case "RIGHT": return IrCore.encodeRc6(0, 91);
            case "OK": return IrCore.encodeRc6(0, 92);
            case "BACK": return IrCore.encodeRc6(0, 10);
            case "INPUT": return IrCore.encodeRc6(0, 56); case "HOME": return IrCore.encodeRc6(0, 84);
            default: return null;
        }
    }

    private IrCore.IrSignal tclNew(String a) {
        switch (a) {
            case "POWER": return IrCore.encodeNecExt(0xC7EA, 0x17);
            case "VOL_UP": return IrCore.encodeNecExt(0xC7EA, 0x0F);
            case "VOL_DOWN": return IrCore.encodeNecExt(0xC7EA, 0x10);
            case "UP": return IrCore.encodeNecExt(0xC7EA, 0x19);
            case "DOWN": return IrCore.encodeNecExt(0xC7EA, 0x33);
            case "LEFT": return IrCore.encodeNecExt(0xC7EA, 0x1E);
            case "RIGHT": return IrCore.encodeNecExt(0xC7EA, 0x2D);
            case "OK": return IrCore.encodeNecExt(0xC7EA, 0x2A);
            case "HOME": return IrCore.encodeNecExt(0xC7EA, 0x03);
            case "EXIT": return IrCore.encodeNecExt(0xC7EA, 0x66);
            default: return null;
        }
    }

    private IrCore.IrSignal signalFor(String cat, String brand, String action) {
        try {
            boolean digit = action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) <= '9';
            switch (cat) {
                case "TV":
                    switch (brand) {
                        case "Samsung": return samsung(action, digit);
                        case "LG": return lg(action, digit);
                        case "Sony": return sony(action, digit);
                        case "Panasonic": return "POWER".equals(action) ? IrCore.encodePanasonic48(10705, 2164260864L) : null;
                        case "Philips": return philips(action, digit);
                        case "Xiaomi": return "POWER".equals(action) ? IrCore.encodeNecExt(12554, 69) : null;
                        case "TCL (new)": return tclNew(action);
                        case "Sharp": return "POWER".equals(action) ? IrCore.encodeNec(0x01, 69) : null;
                        case "Haier": return "POWER".equals(action) ? IrCore.encodeNec(0x04, 69) : null;
                        default: return "POWER".equals(action) ? IrCore.encodeNec(0x00, 69) : null; // TCL clone + old clones
                    }
                case "Box": return "POWER".equals(action) ? IrCore.encodeNec("DVB-T2".equals(brand) ? 0x01 : 0x00, 69) : null;
                case "AC":
                    if ("OFF".equals(action)) {
                        if ("Gree".equals(brand)) return IrCore.buildGreeLike(false, 1, 26, 0);
                        if ("Midea".equals(brand)) return IrCore.buildMideaLike(false, 1, 26, 0);
                        return null;
                    }
                    switch (brand) {
                        case "Gree": return "POWER".equals(action) ? IrCore.buildGreeLike(true, 1, 26, 0) : null;
                        case "Midea": return "POWER".equals(action) ? IrCore.buildMideaLike(true, 1, 26, 0) : null;
                        case "Haier": return "POWER".equals(action) ? IrCore.encodeNec(29, 102) : null;
                        case "Daikin": return "POWER".equals(action) ? IrCore.encodeNec(11, 102) : null;
                        default: return "POWER".equals(action) ? IrCore.encodeNec(0x00, 69) : null;
                    }
                case "Fan/Light": return "POWER".equals(action) ? IrCore.encodeNec("Midea".equals(brand) ? 0x05 : 0x00, 69) : null;
                default: return "POWER".equals(action) ? IrCore.encodeNec("DVD".equals(brand) ? 0x03 : 0x06, 69) : null;
            }
        } catch (Exception e) { return null; }
    }

    private final Runnable sweepRunnable = new Runnable() {
        @Override public void run() {
            if (!sweeping) return;
            List<IrCore.SweepItem> list = IrCore.getEmergencySweep();
            if (sweepIdx >= list.size()) {
                sweeping = false;
                sweepStatus.setText("Done");
                stopBtn.setText("START SWEEP");
                return;
            }
            IrCore.SweepItem item = list.get(sweepIdx);
            sweepStatus.setText((sweepIdx + 1) + "/" + list.size() + " " + item.name);
            transmit(item.make.make(), item.name);
            sweepIdx++;
            handler.postDelayed(this, sweepDelay);
        }
    };

    private void loadState() {
        try {
            savedLabel.setText(prefs.getString("saved_name", "No saved device"));
            history.clear();
            String h = prefs.getString("history", "");
            if (!h.isEmpty()) {
                String[] parts = h.split("\n");
                for (int i = 0; i < Math.min(parts.length, 20); i++)
                    if (!parts[i].isEmpty()) history.add(parts[i]);
            }
            renderHistory();
        } catch (Exception ignored) {}
    }

    private void renderHistory() {
        if (history.isEmpty()) historyView.setText("Empty");
        else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < history.size(); i++) { if (i > 0) sb.append('\n'); sb.append(history.get(i)); }
            historyView.setText(sb.toString());
        }
    }

    private void logHistory(String name) {
        try {
            history.add(0, name);
            while (history.size() > 20) history.remove(history.size() - 1);
            renderHistory();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < history.size(); i++) { if (i > 0) sb.append('\n'); sb.append(history.get(i)); }
            prefs.edit().putString("history", sb.toString()).apply();
        } catch (Exception ignored) {}
    }

    private boolean transmit(IrCore.IrSignal sig, String name) {
        if (ir == null || !ir.hasIrEmitter()) return false;
        if (sig == null || !IrCore.isAllowed(sig.freq, sig.pattern, ir.getCarrierFrequencies())) return false;
        try {
            ir.transmit(sig.freq, sig.pattern);
            lastName = name;
            lastSig = sig;
            logHistory(name);
            return true;
        } catch (Exception e) { return false; }
    }

    private void fire(String action) {
        IrCore.IrSignal s = signalFor(curCat(), curBrand(), action);
        if (s == null) Toast.makeText(this, "No code for " + curBrand(), Toast.LENGTH_SHORT).show();
        else transmit(s, curCat() + " " + curBrand() + " " + action);
    }

    private Button keyBtn(LinearLayout row, String label, final String action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(18f);
        b.setMinHeight(130);
        b.setOnClickListener(v -> fire(action));
        row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }

    private void gap(LinearLayout row) {
        row.addView(new Space(this), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private Button bigBtn(String label, View.OnClickListener fn) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(22f);
        b.setMinHeight(160);
        b.setOnClickListener(fn);
        return b;
    }

    private void midBtn(LinearLayout layout, String label, View.OnClickListener fn) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(20f);
        b.setMinHeight(150);
        b.setOnClickListener(fn);
        layout.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private String curCat() {
        try { return cats[Math.min(Math.max(catSpin.getSelectedItemPosition(), 0), cats.length - 1)]; }
        catch (Exception e) { return "TV"; }
    }

    private String curBrand() {
        try {
            String[] br = brandsFor(curCat());
            return br[Math.min(Math.max(brandSpin.getSelectedItemPosition(), 0), br.length - 1)];
        } catch (Exception e) { return "TCL clone"; }
    }

    private void refreshBrands() {
        try {
            brandSpin.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, brandsFor(curCat())));
        } catch (Exception ignored) {}
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("vetted_ir", Context.MODE_PRIVATE);
        try { ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE); } catch (Exception e) { ir = null; }
        final boolean hasIr = ir != null && ir.hasIrEmitter();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(tabs);

        final LinearLayout remoteBox = new LinearLayout(this);
        remoteBox.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout savedBox = new LinearLayout(this);
        savedBox.setOrientation(LinearLayout.VERTICAL);
        savedBox.setVisibility(View.GONE);
        final LinearLayout histBox = new LinearLayout(this);
        histBox.setOrientation(LinearLayout.VERTICAL);
        histBox.setVisibility(View.GONE);
        final LinearLayout setupBox = new LinearLayout(this);
        setupBox.setOrientation(LinearLayout.VERTICAL);
        setupBox.setVisibility(View.GONE);
        final LinearLayout infoBox = new LinearLayout(this);
        infoBox.setOrientation(LinearLayout.VERTICAL);
        infoBox.setVisibility(View.GONE);
        final LinearLayout[] boxes = {remoteBox, savedBox, histBox, setupBox, infoBox};
        String[] tabNames = {"Remote", "Saved", "History", "Setup", "Info"};
        for (int i = 0; i < tabNames.length; i++) {
            Button b = new Button(this);
            b.setText(tabNames[i]);
            b.setTextSize(16f);
            b.setMinHeight(140);
            final int idx = i;
            b.setOnClickListener(v -> {
                for (int j = 0; j < boxes.length; j++) boxes[j].setVisibility(j == idx ? View.VISIBLE : View.GONE);
            });
            tabs.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(remoteBox);
        root.addView(savedBox);
        root.addView(histBox);
        root.addView(setupBox);
        root.addView(infoBox);

        TextView status = new TextView(this);
        status.setTextSize(18f);
        status.setText(hasIr ? "IR READY" : "NO IR");
        remoteBox.addView(status);

        sweepStatus = new TextView(this);
        sweepStatus.setTextSize(18f);
        remoteBox.addView(sweepStatus);

        catSpin = new Spinner(this);
        catSpin.setMinimumHeight(150);
        catSpin.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats));
        remoteBox.addView(catSpin);
        brandSpin = new Spinner(this);
        brandSpin.setMinimumHeight(150);
        remoteBox.addView(brandSpin);
        catSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { refreshBrands(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        refreshBrands();

        stopBtn = bigBtn("START SWEEP", v -> {
            if (sweeping) { sweeping = false; stopBtn.setText("START SWEEP"); }
            else { sweeping = true; sweepIdx = 0; stopBtn.setText("STOP"); handler.post(sweepRunnable); }
        });
        remoteBox.addView(stopBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        remoteBox.addView(bigBtn("POWER", v -> {
            IrCore.IrSignal s = signalFor(curCat(), curBrand(), "POWER");
            if (s != null) transmit(s, curCat() + " " + curBrand() + " POWER");
        }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(row1);
        Button up = new Button(this);
        up.setText("VOL +"); up.setTextSize(20f); up.setMinHeight(150);
        up.setOnClickListener(v -> { IrCore.IrSignal s = signalFor(curCat(), curBrand(), "VOL_UP"); if (s != null) transmit(s, curCat() + " " + curBrand() + " VOL+"); });
        row1.addView(up, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button down = new Button(this);
        down.setText("VOL -"); down.setTextSize(20f); down.setMinHeight(150);
        down.setOnClickListener(v -> { IrCore.IrSignal s = signalFor(curCat(), curBrand(), "VOL_DOWN"); if (s != null) transmit(s, curCat() + " " + curBrand() + " VOL-"); });
        row1.addView(down, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(row2);
        Button chUp = new Button(this);
        chUp.setText("CH +"); chUp.setTextSize(20f); chUp.setMinHeight(150);
        chUp.setOnClickListener(v -> { IrCore.IrSignal s = signalFor(curCat(), curBrand(), "CH_UP"); if (s != null) transmit(s, curCat() + " " + curBrand() + " CH+"); });
        row2.addView(chUp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button chDown = new Button(this);
        chDown.setText("CH -"); chDown.setTextSize(20f); chDown.setMinHeight(150);
        chDown.setOnClickListener(v -> { IrCore.IrSignal s = signalFor(curCat(), curBrand(), "CH_DOWN"); if (s != null) transmit(s, curCat() + " " + curBrand() + " CH-"); });
        row2.addView(chDown, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        midBtn(remoteBox, "MUTE / INPUT", v -> {
            IrCore.IrSignal s = signalFor(curCat(), curBrand(), "MUTE");
            if (s != null) transmit(s, curCat() + " " + curBrand() + " MUTE");
        });
        midBtn(remoteBox, "ALL AC OFF", v -> {
            sweeping = false;
            transmit(IrCore.buildGreeLike(false, 1, 26, 0), "AC Gree OFF");
            transmit(IrCore.buildMideaLike(false, 1, 26, 0), "AC Midea OFF");
            Toast.makeText(this, "Sent", Toast.LENGTH_SHORT).show();
        });
        TextView numTitle = new TextView(this);
        numTitle.setTextSize(18f); numTitle.setText("Numbers (direct tune):");
        remoteBox.addView(numTitle);
        String[][] pad = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}};
        for (String[] r : pad) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            remoteBox.addView(row);
            for (String d : r) keyBtn(row, d, d);
        }
        LinearLayout padLast = new LinearLayout(this);
        padLast.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(padLast);
        keyBtn(padLast, "LAST", "LAST");
        keyBtn(padLast, "0", "0");
        keyBtn(padLast, "SOURCE", "INPUT");
        TextView navTitle = new TextView(this);
        navTitle.setTextSize(18f); navTitle.setText("Navigate:");
        remoteBox.addView(navTitle);
        LinearLayout nav1 = new LinearLayout(this);
        nav1.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(nav1);
        gap(nav1); keyBtn(nav1, "Up", "UP"); gap(nav1);
        LinearLayout nav2 = new LinearLayout(this);
        nav2.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(nav2);
        keyBtn(nav2, "Left", "LEFT"); keyBtn(nav2, "OK", "OK"); keyBtn(nav2, "Right", "RIGHT");
        LinearLayout nav3 = new LinearLayout(this);
        nav3.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(nav3);
        gap(nav3); keyBtn(nav3, "Down", "DOWN"); gap(nav3);
        TextView fnTitle = new TextView(this);
        fnTitle.setTextSize(18f); fnTitle.setText("Menu:");
        remoteBox.addView(fnTitle);
        LinearLayout fn1 = new LinearLayout(this);
        fn1.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(fn1);
        keyBtn(fn1, "MENU", "MENU"); keyBtn(fn1, "EXIT", "EXIT"); keyBtn(fn1, "BACK", "BACK");
        LinearLayout fn2 = new LinearLayout(this);
        fn2.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(fn2);
        keyBtn(fn2, "HOME", "HOME"); keyBtn(fn2, "GUIDE", "GUIDE"); keyBtn(fn2, "INFO", "INFO");
        TextView trTitle = new TextView(this);
        trTitle.setTextSize(18f); trTitle.setText("Playback:");
        remoteBox.addView(trTitle);
        LinearLayout tr1 = new LinearLayout(this);
        tr1.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(tr1);
        keyBtn(tr1, "<<", "REW"); keyBtn(tr1, "Play", "PLAY");
        keyBtn(tr1, "Pause", "PAUSE"); keyBtn(tr1, ">>", "FF");
        LinearLayout tr2 = new LinearLayout(this);
        tr2.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(tr2);
        keyBtn(tr2, "Stop", "STOP"); keyBtn(tr2, "Rec", "REC"); gap(tr2);
        TextView colTitle = new TextView(this);
        colTitle.setTextSize(18f); colTitle.setText("Colors:");
        remoteBox.addView(colTitle);
        LinearLayout colr = new LinearLayout(this);
        colr.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(colr);
        keyBtn(colr, "R", "RED"); keyBtn(colr, "G", "GREEN");
        keyBtn(colr, "Y", "YELLOW"); keyBtn(colr, "B", "BLUE");
        TextView hdTitle = new TextView(this);
        hdTitle.setTextSize(18f); hdTitle.setText("HDMI direct:");
        remoteBox.addView(hdTitle);
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        remoteBox.addView(hdr);
        keyBtn(hdr, "HD1", "HDMI1"); keyBtn(hdr, "HD2", "HDMI2");
        keyBtn(hdr, "HD3", "HDMI3"); keyBtn(hdr, "HD4", "HDMI4");

        TextView svTitle = new TextView(this);
        svTitle.setTextSize(20f); svTitle.setText("Saved device");
        savedBox.addView(svTitle);
        savedLabel = new TextView(this);
        savedLabel.setTextSize(18f);
        savedBox.addView(savedLabel);
        midBtn(savedBox, "Save last", v -> {
            if (lastName.isEmpty() || lastSig == null) Toast.makeText(this, "Nothing", Toast.LENGTH_SHORT).show();
            else {
                try {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < lastSig.pattern.length; i++) { if (i > 0) sb.append(','); sb.append(lastSig.pattern[i]); }
                    prefs.edit().putString("saved_name", lastName).putString("saved_pat", sb.toString()).putInt("saved_freq", lastSig.freq).apply();
                    savedLabel.setText(lastName);
                } catch (Exception ignored) {}
            }
        });
        midBtn(savedBox, "Send saved", v -> {
            try {
                String n = prefs.getString("saved_name", "");
                int f = prefs.getInt("saved_freq", 0);
                String p = prefs.getString("saved_pat", "");
                if (n.isEmpty() || f == 0 || p.isEmpty()) Toast.makeText(this, "Empty", Toast.LENGTH_SHORT).show();
                else {
                    String[] parts = p.split(",");
                    int[] pat = new int[parts.length];
                    for (int i = 0; i < parts.length; i++) pat[i] = Math.min(2000000, Math.max(1, Integer.parseInt(parts[i])));
                    transmit(new IrCore.IrSignal(f, pat), n);
                }
            } catch (Exception ignored) {}
        });
        midBtn(savedBox, "Clear saved", v -> {
            try { prefs.edit().remove("saved_name").remove("saved_pat").remove("saved_freq").apply(); } catch (Exception ignored) {}
            savedLabel.setText("No saved device");
        });

        TextView hTitle = new TextView(this);
        hTitle.setTextSize(20f); hTitle.setText("History last 20");
        histBox.addView(hTitle);
        historyView = new TextView(this);
        historyView.setTextSize(18f);
        histBox.addView(historyView);
        midBtn(histBox, "Clear history", v -> {
            history.clear();
            renderHistory();
            try { prefs.edit().remove("history").apply(); } catch (Exception ignored) {}
        });

        TextView stTitle = new TextView(this);
        stTitle.setTextSize(20f); stTitle.setText("Settings");
        setupBox.addView(stTitle);
        TextView delayLabel = new TextView(this);
        delayLabel.setTextSize(18f); delayLabel.setText("Sweep delay 1300ms");
        setupBox.addView(delayLabel);
        midBtn(setupBox, "Delay 800ms", v -> { sweepDelay = 800L; delayLabel.setText("Sweep delay 800ms"); });
        midBtn(setupBox, "Delay 1300ms", v -> { sweepDelay = 1300L; delayLabel.setText("Sweep delay 1300ms"); });
        midBtn(setupBox, "Delay 2000ms", v -> { sweepDelay = 2000L; delayLabel.setText("Sweep delay 2000ms"); });
        midBtn(setupBox, "Toggle keep screen", v -> {
            keepOn = !keepOn;
            try {
                if (keepOn) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } catch (Exception ignored) {}
        });

        TextView infoTitle = new TextView(this);
        infoTitle.setTextSize(20f); infoTitle.setText("Info");
        infoBox.addView(infoTitle);
        TextView info = new TextView(this);
        info.setTextSize(17f);
        info.setText("Universal Remote v1 (URv1)\nOffline. TRANSMIT_IR only.\nPick category then brand, hit POWER.\nSweep tries all when unknown.\nSave stores locally only.");
        infoBox.addView(info);

        loadState();
        if (keepOn) {
            try { getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } catch (Exception ignored) {}
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onPause() {
        super.onPause();
        sweeping = false;
        handler.removeCallbacksAndMessages(null);
        try { getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } catch (Exception ignored) {}
    }

    @Override protected void onDestroy() {
        sweeping = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
