package com.mila.ortyxtim;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public abstract class StaffWebActivity extends Activity {
    protected abstract int slot();
    private WebView web;
    private ProgressBar progress;
    private String staffName = "Staff", startUrl = "";
    private ValueCallback<Uri[]> fileCallback;
    private static final int REQ_FILE = 77;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // KUNCI sesi terpisah: suffix data directory unik per slot, sebelum WebView dibuat.
        // Tiap Activity berjalan di proses sendiri (:staffN di manifest).
        try { WebView.setDataDirectorySuffix("staff" + slot()); } catch (Exception ignored) {}

        staffName = getIntent().getStringExtra("name");
        if (staffName == null) staffName = "Staff " + slot();
        startUrl = normalize(getIntent().getStringExtra("url"));

        // Layout layar sesi: bilah atas ringkas menempel di atas, strip catatan tipis,
        // lalu WebView mengisi seluruh sisa layar. Tinggi tiap bagian ditentukan
        // eksplisit agar tidak ada area kosong raksasa (bug v2.0: tombol bawaan
        // Android ber-minWidth 88dp menjepit judul sampai lebar ~0, teks judul
        // membungkus per karakter dan bilah atas membengkak memenuhi layar).
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.TOP);
        root.setBackgroundColor(0xFF0B1030);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(4), dp(6), dp(4));
        bar.setBackgroundColor(0xFF141B4D);

        Button back = smallBtn("‹");
        back.setContentDescription("Kembali");
        back.setOnClickListener(v -> goBack());
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        titles.setPadding(dp(4), 0, dp(4), 0);
        TextView title = new TextView(this);
        title.setText(staffName);
        title.setTextColor(Color.WHITE); title.setTextSize(15);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView subtitle = new TextView(this);
        subtitle.setText("Sesi terpisah • slot " + slot());
        subtitle.setTextColor(0xFF9FD8F5); subtitle.setTextSize(11);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titles.addView(title, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        titles.addView(subtitle, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Button reload = smallBtn("⟳");
        reload.setContentDescription("Muat ulang");
        reload.setOnClickListener(v -> { if (web!=null) web.reload(); });
        Button browser = smallBtn("Browser");
        browser.setOnClickListener(v -> openBrowser());
        Button logout = smallBtn("Keluar sesi");
        logout.setOnClickListener(v -> confirmLogout());
        bar.addView(back, fixedBtn(dp(44)));
        bar.addView(titles, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(reload, fixedBtn(dp(44)));
        bar.addView(browser, wrapBtn());
        bar.addView(logout, wrapBtn());
        root.addView(bar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        TextView note = new TextView(this);
        note.setText("🔒 Login langsung di situs resmi. Aplikasi ini tidak menyimpan password-mu.");
        note.setTextColor(0xFFBFE9FF); note.setTextSize(11);
        note.setMaxLines(2);
        note.setPadding(dp(12), dp(5), dp(12), dp(5));
        root.addView(note, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root, new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setupWeb();

        if (startUrl == null) {
            new AlertDialog.Builder(this)
                .setTitle("URL belum benar")
                .setMessage("Alamat situs untuk " + staffName + " kosong atau tidak valid. Perbaiki lewat tombol ⚙ di kartu staff ya, Bos.")
                .setPositiveButton("Kembali", (d,w) -> finish())
                .show();
        } else if (saved != null) {
            web.restoreState(saved);
            if (web.getUrl() == null) web.loadUrl(startUrl);
        } else {
            web.loadUrl(startUrl);
        }
    }

    private void setupWeb() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        String ua = s.getUserAgentString();
        if (ua != null) s.setUserAgentString(ua.replace("; wv", ""));
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req.getUrl().toString();
                if (u.startsWith("http://") || u.startsWith("https://")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
                catch (Exception e) { Toast.makeText(StaffWebActivity.this,
                    "Tidak ada aplikasi untuk membuka tautan ini.", Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame())
                    Toast.makeText(StaffWebActivity.this,
                        "Halaman gagal dimuat. Cek internet lalu ketuk ⟳, atau buka lewat Browser.",
                        Toast.LENGTH_LONG).show();
            }
            @Override public void onPageFinished(WebView v, String url) {
                CookieManager.getInstance().flush();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                progress.setProgress(p);
                progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    Intent i = params.createIntent();
                    startActivityForResult(i, REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    Toast.makeText(StaffWebActivity.this,
                        "Pemilih file tidak tersedia di HP ini.", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });
        web.setDownloadListener((url, ua2, cd, mime, len) -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
            catch (Exception e) { Toast.makeText(this, "Unduhan tidak bisa dibuka.", Toast.LENGTH_SHORT).show(); }
        });
    }

    private String normalize(String u) {
        if (u == null) return null;
        u = u.trim();
        if (u.isEmpty()) return null;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        try {
            Uri uri = Uri.parse(u);
            if (uri.getHost() == null || !uri.getHost().contains(".")) return null;
            return u;
        } catch (Exception e) { return null; }
    }

    private void openBrowser() {
        String u = web != null && web.getUrl() != null ? web.getUrl() : startUrl;
        if (u == null) { Toast.makeText(this, "URL belum benar, perbaiki di ⚙ dulu ya.", Toast.LENGTH_LONG).show(); return; }
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
        catch (Exception e) { Toast.makeText(this, "Browser tidak ditemukan.", Toast.LENGTH_SHORT).show(); }
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
            .setTitle("Keluar sesi " + staffName + "?")
            .setMessage("Cookie dan data login HANYA untuk staff ini yang dihapus. Staff lain tetap login.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar sesi", (d,w) -> {
                try {
                    CookieManager cm = CookieManager.getInstance();
                    cm.removeAllCookies(null); cm.flush();
                    WebStorage.getInstance().deleteAllData();
                    if (web != null) {
                        web.clearCache(true); web.clearHistory(); web.clearFormData();
                        if (startUrl != null) web.loadUrl(startUrl);
                    }
                    Toast.makeText(this, "Sesi " + staffName + " sudah keluar.", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Gagal menghapus sesi, coba lagi ya.", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void goBack() {
        if (web != null && web.canGoBack()) web.goBack(); else finish();
    }
    @Override public void onBackPressed() { goBack(); }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    result = new Uri[n];
                    for (int i=0;i<n;i++) result[i] = data.getClipData().getItemAt(i).getUri();
                } else if (data.getData() != null) result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }
    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        if (web != null) web.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }
    private Button smallBtn(String t) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(13);
        b.setAllCaps(false);
        b.setSingleLine(true);
        // Hapus ukuran minimum bawaan Button (minWidth 88dp) yang menyebabkan
        // tombol memenuhi bilah atas dan menjepit judul di layar sempit.
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackgroundColor(0xFF1E2A6B);
        b.setPadding(dp(8), dp(4), dp(8), dp(4));
        return b;
    }
    private LinearLayout.LayoutParams fixedBtn(int w) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, dp(44));
        lp.setMargins(dp(2), 0, dp(2), 0);
        return lp;
    }
    private LinearLayout.LayoutParams wrapBtn() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        lp.setMargins(dp(2), 0, dp(2), 0);
        return lp;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
