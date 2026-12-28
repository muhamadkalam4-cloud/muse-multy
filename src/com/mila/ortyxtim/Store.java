package com.mila.ortyxtim;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

class Staff {
    long id; String name, type, task, url, photo; int color, slot;
    long lastOpened; boolean favorite;
    Staff(long id, String name, String type, String task, String url, int color, int slot, String photo) {
        this.id=id; this.name=name; this.type=type; this.task=task; this.url=url;
        this.color=color; this.slot=slot; this.photo=photo==null?"":photo;
    }
    String subtitle() {
        if ("AGY".equals(type)) return "⚙ AGY · Antigravity — " + task;
        return "✦ " + type + " — " + task;
    }
    String initials() {
        String n = name.trim(); if (n.isEmpty()) return "?";
        String[] p = n.split("\\s+");
        if (p.length >= 2 && Character.isDigit(p[1].charAt(0)))
            return ("" + p[0].charAt(0) + p[1].charAt(0)).toUpperCase();
        if ("AGY".equalsIgnoreCase(n)) return "AG";
        return n.substring(0, Math.min(2, n.length())).toUpperCase();
    }
}

class Store {
    static final int MAX_SLOT = 12;
    static final String[] TYPES = {"Muse", "AGY", "GPT", "Lainnya"};
    static String defaultUrl(String type) {
        if ("GPT".equals(type)) return "https://chatgpt.com";
        if ("AGY".equals(type)) return "https://antigravity.google";
        return "https://muse.ai";
    }
    private static File file(Context c) { return new File(c.getFilesDir(), "staff.json"); }

    static List<Staff> load(Context c) {
        List<Staff> out = new ArrayList<>();
        try {
            File f = file(c);
            if (!f.exists()) { out = seed(); save(c, out); return out; }
            String s = read(f);
            JSONArray a = new JSONArray(s);
            for (int i=0;i<a.length();i++) {
                JSONObject o = a.getJSONObject(i);
                Staff st = new Staff(o.optLong("id", i+1), o.optString("name","Staff"),
                    o.optString("type","Muse"), o.optString("task",""),
                    o.optString("url", defaultUrl(o.optString("type","Muse"))),
                    o.optInt("color", 0xFF1565C0), o.optInt("slot", i+1), o.optString("photo",""));
                st.lastOpened = o.optLong("lastOpened", 0);
                st.favorite = o.optBoolean("favorite", false);
                out.add(st);
            }
        } catch (Exception e) { if (out.isEmpty()) out = seed(); }
        return out;
    }
    static List<Staff> seed() {
        List<Staff> l = new ArrayList<>();
        l.add(new Staff(1,"Lloyd Tukang jarah","Muse","Staff 1",defaultUrl("Muse"),0xFF283593,1,""));
        l.add(new Staff(2,"Agent 2","Muse","Staff 2",defaultUrl("Muse"),0xFF00A86B,2,""));
        l.add(new Staff(3,"Tsunade","Muse","Staff 3",defaultUrl("Muse"),0xFF7B1FA2,3,""));
        l.add(new Staff(4,"AGY","AGY","Coding",defaultUrl("AGY"),0xFFF59E0B,4,""));
        return l;
    }
    static void save(Context c, List<Staff> list) {
        try {
            JSONArray a = new JSONArray();
            for (Staff s : list) {
                JSONObject o = new JSONObject();
                o.put("id",s.id); o.put("name",s.name); o.put("type",s.type);
                o.put("task",s.task); o.put("url",s.url); o.put("color",s.color);
                o.put("slot",s.slot); o.put("photo",s.photo);
                o.put("lastOpened",s.lastOpened); o.put("favorite",s.favorite);
                a.put(o);
            }
            write(file(c), a.toString());
        } catch (Exception ignored) {}
    }
    static int freeSlot(List<Staff> list) {
        boolean[] used = new boolean[MAX_SLOT+1];
        for (Staff s : list) if (s.slot>=1 && s.slot<=MAX_SLOT) used[s.slot]=true;
        for (int i=1;i<=MAX_SLOT;i++) if (!used[i]) return i;
        return -1;
    }
    static String read(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        byte[] b = new byte[(int)f.length()]; int n=0, r;
        while ((r=in.read(b,n,b.length-n))>0) n+=r;
        in.close(); return new String(b,0,n,"UTF-8");
    }
    static void write(File f, String s) throws Exception {
        FileOutputStream o = new FileOutputStream(f);
        o.write(s.getBytes("UTF-8")); o.close();
    }

    // ---- ekspor / impor konfigurasi staff (tanpa password & sesi login) ----
    static String exportJson(List<Staff> list) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "MUSE MULTY");
        root.put("format", 1);
        root.put("exportedAt", System.currentTimeMillis());
        root.put("catatan", "Cadangan konfigurasi staff saja. Sesi login dan password tidak ikut tercadangkan.");
        JSONArray a = new JSONArray();
        for (Staff s : list) {
            JSONObject o = new JSONObject();
            o.put("name", s.name); o.put("type", s.type); o.put("task", s.task);
            o.put("url", s.url); o.put("color", s.color); o.put("slot", s.slot);
            o.put("favorite", s.favorite); o.put("lastOpened", s.lastOpened);
            a.put(o);
        }
        root.put("staff", a);
        return root.toString(2);
    }
    static List<Staff> importJson(String text) throws Exception {
        JSONArray a;
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.startsWith("[")) a = new JSONArray(trimmed);
        else {
            JSONObject root = new JSONObject(trimmed);
            a = root.optJSONArray("staff");
            if (a == null) throw new Exception("File ini tidak berisi daftar staff MUSE MULTY.");
        }
        if (a.length() == 0) throw new Exception("Daftar staff di file ini kosong.");
        if (a.length() > MAX_SLOT) throw new Exception("File berisi lebih dari " + MAX_SLOT + " staff, melebihi slot sesi yang tersedia.");
        List<Staff> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) throw new Exception("Data staff ke-" + (i+1) + " tidak valid.");
            String name = o.optString("name", "").trim();
            if (name.isEmpty()) throw new Exception("Staff ke-" + (i+1) + " tidak punya nama.");
            String type = o.optString("type", "Muse");
            boolean known = false;
            for (String k : TYPES) if (k.equals(type)) known = true;
            if (!known) type = "Lainnya";
            String url = o.optString("url", "").trim();
            if (url.isEmpty()) url = defaultUrl(type);
            int slot = o.optInt("slot", 0);
            boolean slotFree = slot >= 1 && slot <= MAX_SLOT;
            if (slotFree) for (Staff s : out) if (s.slot == slot) slotFree = false;
            if (!slotFree) slot = freeSlot(out);
            if (slot < 0) throw new Exception("Slot sesi penuh, maksimal " + MAX_SLOT + " staff.");
            Staff st = new Staff(System.currentTimeMillis() + i, name, type,
                o.optString("task", ""), url, o.optInt("color", 0xFF1565C0), slot, "");
            st.favorite = o.optBoolean("favorite", false);
            st.lastOpened = o.optLong("lastOpened", 0);
            out.add(st);
        }
        return out;
    }

    // ---- PIN (hash SHA-256 + salt) ----
    static String sha256Hex(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    static String newSalt() {
        byte[] b = new byte[16];
        new java.security.SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
