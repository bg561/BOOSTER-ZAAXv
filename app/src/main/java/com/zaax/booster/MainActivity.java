
package com.zaax.booster;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Process;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.messaging.FirebaseMessaging;

import java.io.BufferedReader;
import java.io.FileReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    // ZAAX BLACK CYAN THEME
    private final int BG = Color.rgb(4, 8, 14);
    private final int PANEL = Color.rgb(9, 18, 27);
    private final int PANEL2 = Color.rgb(12, 27, 39);
    private final int NEON = Color.rgb(0, 229, 255);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(145, 174, 190);

    private static final int PAGE_PROFILE = 0;
    private static final int PAGE_LOBI = 1;
    private static final int PAGE_LAB = 2;

    private static final String PREFS = "zaax_game_library";
    private static final String KEY_GAMES = "saved_games";

    private final Handler handler = new Handler();

    private FrameLayout pageContainer;
    private LinearLayout bottomNavigation;

    private TextView profileTab;
    private TextView lobbyTab;
    private TextView labTab;

    private TextView cpuValue, cpuDetail;
    private TextView ramValue, ramDetail;
    private TextView storageValue, storageDetail;
    private TextView networkValue, networkStatus;

    private LinearLayout gameListContainer;
    private ProgressBar ramBar, storageBar;

    private int currentPage = PAGE_LOBI;

    private final ArrayList<String> gamePackages =
            new ArrayList<>();

    private final ArrayList<String> gameNames =
            new ArrayList<>();

    private final String[] featureNames = {
            "BOOST GAME", "ANTI LAG",
            "BOOST PING", "GAMING MONITOR",
            "FAST TOUCH", "REFRESH RATE",
            "DEVICE INFO", "CPU INFO",
            "RESOLUTION", "STORAGE INFO"
    };

    private final String[] featureIcons = {
            "⚡", "◈", "⌁", "▣", "✦",
            "◉", "▤", "⌘", "▧", "▥"
    };

    private final Runnable updateTask = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) return;

            updateDashboard();
            handler.postDelayed(this, 2000);
        }
    };

    private static class AppEntry {
        String name;
        String packageName;

        AppEntry(String name, String packageName) {
            this.name = name;
            this.packageName = packageName;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        if (Build.VERSION.SDK_INT >= 28) {
            getWindow().setNavigationBarDividerColor(PANEL);
        }

        try {
            FirebaseMessaging.getInstance()
                    .subscribeToTopic("zaax_global");
        } catch (Exception ignored) {
        }

        loadGameLibrary();
        discoverInstalledGames();

        buildMainLayout();
        showPage(PAGE_LOBI);
    }

    // =================================================
    // MAIN LAYOUT AND NAVIGATION
    // =================================================

    private void buildMainLayout() {
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setBackgroundColor(BG);

        pageContainer = new FrameLayout(this);
        pageContainer.setBackgroundColor(BG);

        main.addView(pageContainer,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        buildBottomNavigation(main);

        setContentView(main);
    }

    private void buildBottomNavigation(LinearLayout parent) {
        bottomNavigation = new LinearLayout(this);
        bottomNavigation.setOrientation(
                LinearLayout.HORIZONTAL);
        bottomNavigation.setGravity(Gravity.CENTER);
        bottomNavigation.setPadding(
                dp(8), dp(8), dp(8), dp(8));
        bottomNavigation.setBackground(round(PANEL, 20));

        LinearLayout.LayoutParams navParams =
                new LinearLayout.LayoutParams(
                        -1, dp(68));

        navParams.setMargins(
                dp(12), dp(5), dp(12), dp(10));

        parent.addView(bottomNavigation, navParams);

        profileTab = createNavItem("◉", "PROFILE");
        lobbyTab = createNavItem("🎮", "LOBI");
        labTab = createNavItem("⌘", "LAB");

        bottomNavigation.addView(profileTab,
                new LinearLayout.LayoutParams(0, -1, 1));

        bottomNavigation.addView(lobbyTab,
                new LinearLayout.LayoutParams(0, -1, 1));

        bottomNavigation.addView(labTab,
                new LinearLayout.LayoutParams(0, -1, 1));

        profileTab.setOnClickListener(v ->
                showPage(PAGE_PROFILE));

        lobbyTab.setOnClickListener(v ->
                showPage(PAGE_LOBI));

        labTab.setOnClickListener(v ->
                showPage(PAGE_LAB));
    }

    private TextView createNavItem(String icon, String label) {
        TextView item = new TextView(this);

        item.setText(icon + "\n" + label);
        item.setTextSize(11);
        item.setGravity(Gravity.CENTER);
        item.setLineSpacing(dp(3), 1f);
        item.setTypeface(
                Typeface.DEFAULT, Typeface.BOLD);
        item.setPadding(dp(5), dp(4), dp(5), dp(4));

        return item;
    }

    private void showPage(int page) {
        currentPage = page;

        pageContainer.removeAllViews();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(
                dp(18), dp(20), dp(18), dp(28));

        scroll.addView(root);

        if (page == PAGE_PROFILE) {
            buildProfilePage(root);
        } else if (page == PAGE_LOBI) {
            buildLobbyPage(root);
        } else {
            buildLabPage(root);
        }

        pageContainer.addView(scroll,
                new FrameLayout.LayoutParams(-1, -1));

        updateNavigationStyle();
        updateDashboard();
    }

    private void updateNavigationStyle() {
        if (profileTab == null) return;

        styleNavItem(profileTab,
                currentPage == PAGE_PROFILE);

        styleNavItem(lobbyTab,
                currentPage == PAGE_LOBI);

        styleNavItem(labTab,
                currentPage == PAGE_LAB);
    }

    private void styleNavItem(TextView item, boolean selected) {
        item.setTextColor(selected ? NEON : MUTED);
        item.setBackground(
                round(selected ? PANEL2 : PANEL, 15));
    }

    // =================================================
    // SHARED PAGE HEADER
    // =================================================

    private void addPageHeader(
            LinearLayout root,
            String title,
            String subtitle) {

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);

        TextView logo = text(
                "ZAAX", 30, NEON, true);

        logo.setLetterSpacing(0.10f);

        header.addView(logo);

        header.addView(text(
                title, 18, WHITE, true));

        addSpace(header, 4);

        header.addView(text(
                subtitle, 11, MUTED, false));

        root.addView(header);
        addSpace(root, 22);
    }

    // =================================================
    // PAGE 1 - PROFILE
    // =================================================

    private void buildProfilePage(LinearLayout root) {
        addPageHeader(
                root,
                "USER PROFILE",
                "Your ZAAX identity and device information");

        LinearLayout profileCard = card(PANEL2);
        profileCard.setPadding(
                dp(20), dp(22), dp(20), dp(22));

        TextView avatar = text(
                "ZX", 38, NEON, true);

        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(round(BG, 50));

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(
                        dp(90), dp(90));

        avatarParams.gravity = Gravity.CENTER;
        profileCard.addView(avatar, avatarParams);

        addSpace(profileCard, 15);

        TextView owner = text(
                "OWNER ALBY", 21, WHITE, true);

        owner.setGravity(Gravity.CENTER);
        profileCard.addView(owner);

        TextView role = text(
                "ZAAX SYSTEM USER", 10, NEON, true);

        role.setGravity(Gravity.CENTER);
        profileCard.addView(role);

        addSpace(profileCard, 17);

        TextView status = text(
                "● ZAAX SYSTEM ACTIVE",
                11, NEON, true);

        status.setGravity(Gravity.CENTER);
        profileCard.addView(status);

        root.addView(profileCard);

        addSpace(root, 22);

        addSection(root,
                "DEVICE INFORMATION",
                "Current Android device details");

        addSpace(root, 12);

        LinearLayout device = card(PANEL);
        device.setPadding(
                dp(16), dp(16), dp(16), dp(16));

        addInfoRow(device, "MODEL", Build.MODEL);
        addInfoRow(device, "BRAND", Build.BRAND);
        addInfoRow(device, "ANDROID",
                Build.VERSION.RELEASE);
        addInfoRow(device, "SDK",
                String.valueOf(Build.VERSION.SDK_INT));
        addInfoRow(device, "PROCESS ID",
                String.valueOf(Process.myPid()));
        addInfoRow(device, "CPU CORES",
                String.valueOf(
                        Runtime.getRuntime()
                                .availableProcessors()));

        root.addView(device);

        addSpace(root, 22);

        addSection(root,
                "ABOUT ZAAX",
                "Booster project information");

        addSpace(root, 12);

        LinearLayout about = card(PANEL);
        about.setPadding(
                dp(16), dp(16), dp(16), dp(16));

        about.addView(text(
                "BOOSTER ZAAX", 17, NEON, true));

        addSpace(about, 7);

        about.addView(text(
                "ULTIMATE BOOSTER • VERSION 2.0",
                11, WHITE, true));

        addSpace(about, 10);

        about.addView(text(
                "A gaming utility dashboard for device "
                        + "monitoring, game organization, "
                        + "and quick access to Android settings.",
                12, MUTED, false));

        addSpace(about, 16);

        about.addView(text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                10, NEON, true));

        root.addView(about);

        addSpace(root, 20);

        Button deviceInfoButton =
                featureButton("▤", "FULL DEVICE INFO");

        deviceInfoButton.setOnClickListener(v ->
                deviceInfo());

        root.addView(deviceInfoButton);
    }

    private void addInfoRow(
            LinearLayout parent,
            String label,
            String value) {

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        TextView left = text(
                label, 10, MUTED, true);

        TextView right = text(
                value == null ? "N/A" : value,
                12, WHITE, true);

        right.setGravity(Gravity.RIGHT);

        row.addView(left,
                new LinearLayout.LayoutParams(0, -2, 1));

        row.addView(right);

        parent.addView(row);
    }

    // =================================================
    // PAGE 2 - LOBI / GAME CORNER
    // =================================================

    private void buildLobbyPage(LinearLayout root) {
        addPageHeader(
                root,
                "GAME LOBBY",
                "Your games. Your space. Powered by ZAAX.");

        LinearLayout hero = card(PANEL2);
        hero.setPadding(
                dp(20), dp(20), dp(20), dp(20));

        hero.addView(text(
                "ZAAX GAMING CENTER",
                12, NEON, true));

        addSpace(hero, 10);

        hero.addView(text(
                "GAME CORNER",
                29, WHITE, true));

        addSpace(hero, 6);

        hero.addView(text(
                "Manage your installed games in one place.",
                12, MUTED, false));

        addSpace(hero, 17);

        hero.addView(text(
                "● GAME LIBRARY READY",
                10, NEON, true));

        root.addView(hero);

        addSpace(root, 24);

        LinearLayout libraryHeader =
                new LinearLayout(this);

        libraryHeader.setGravity(
                Gravity.CENTER_VERTICAL);

        LinearLayout libraryTitle =
                new LinearLayout(this);

        libraryTitle.setOrientation(
                LinearLayout.VERTICAL);

        libraryTitle.addView(text(
                "GAME LIBRARY",
                17, NEON, true));

        libraryTitle.addView(text(
                "Your installed game collection",
                11, MUTED, false));

        libraryHeader.addView(libraryTitle,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button refresh = smallButton("↻");

        refresh.setOnClickListener(v ->
                refreshGameLibrary());

        libraryHeader.addView(refresh);
        root.addView(libraryHeader);

        addSpace(root, 12);

        LinearLayout library = card(PANEL);
        library.setPadding(
                dp(12), dp(12), dp(12), dp(12));

        gameListContainer = new LinearLayout(this);
        gameListContainer.setOrientation(
                LinearLayout.VERTICAL);

        library.addView(gameListContainer);
        root.addView(library);

        addSpace(root, 12);

        Button addGame = featureButton(
                "+", "ADD GAME");

        addGame.setOnClickListener(v ->
                addGameDialog());

        root.addView(addGame);

        addSpace(root, 20);

        TextView note = text(
                "Game Library hanya menyimpan pilihan "
                        + "aplikasi di ZAAX. Menghapus game "
                        + "dari daftar tidak meng-uninstall aplikasi.",
                10, MUTED, false);

        root.addView(note);

        renderGameLibrary();
    }

    // =================================================
    // PAGE 3 - LAB
    // =================================================

    private void buildLabPage(LinearLayout root) {
        addPageHeader(
                root,
                "ZAAX LAB",
                "Gaming tools and device performance");

        LinearLayout hero = card(PANEL2);
        hero.setPadding(
                dp(18), dp(18), dp(18), dp(18));

        hero.addView(text(
                "PERFORMANCE LAB",
                12, NEON, true));

        addSpace(hero, 8);

        hero.addView(text(
                "MONITOR • TEST • CONTROL",
                19, WHITE, true));

        addSpace(hero, 5);

        hero.addView(text(
                "Device readings and gaming utilities.",
                11, MUTED, false));

        root.addView(hero);

        addSpace(root, 22);

        addSection(root,
                "LIVE MONITORING",
                "Device performance readings");

        addSpace(root, 13);

        LinearLayout cpuCard = card(PANEL);
        cpuCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        cpuCard.addView(text(
                "◉  PROCESSOR",
                13, WHITE, true));

        addSpace(cpuCard, 15);

        cpuValue = text(
                "-- GHz", 34, NEON, true);

        cpuCard.addView(cpuValue);

        cpuDetail = text(
                "Reading processor frequency...",
                11, MUTED, false);

        cpuCard.addView(cpuDetail);

        addSpace(root, 12);
        root.addView(cpuCard);

        LinearLayout ramCard = card(PANEL);
        ramCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        ramCard.addView(text(
                "▣  MEMORY USAGE",
                13, WHITE, true));

        addSpace(ramCard, 12);

        ramValue = text(
                "--%", 29, NEON, true);

        ramCard.addView(ramValue);

        ramDetail = text(
                "Reading memory...", 11, MUTED, false);

        ramCard.addView(ramDetail);

        addSpace(ramCard, 12);

        ramBar = progressBar();
        ramCard.addView(ramBar);

        addSpace(root, 12);
        root.addView(ramCard);

        LinearLayout storageCard = card(PANEL);
        storageCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        storageCard.addView(text(
                "▤  STORAGE",
                13, WHITE, true));

        addSpace(storageCard, 12);

        storageValue = text(
                "--%", 29, NEON, true);

        storageCard.addView(storageValue);

        storageDetail = text(
                "Reading storage...", 11, MUTED, false);

        storageCard.addView(storageDetail);

        addSpace(storageCard, 12);

        storageBar = progressBar();
        storageCard.addView(storageBar);

        addSpace(root, 12);
        root.addView(storageCard);

        LinearLayout networkCard = card(PANEL);
        networkCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        LinearLayout networkHeader =
                new LinearLayout(this);

        networkHeader.setGravity(
                Gravity.CENTER_VERTICAL);

        networkHeader.addView(text(
                "⌁  NETWORK",
                14, WHITE, true),
                new LinearLayout.LayoutParams(0, -2, 1));

        networkStatus = text(
                "CHECKING", 10, NEON, true);

        networkHeader.addView(networkStatus);
        networkCard.addView(networkHeader);

        addSpace(networkCard, 16);

        networkValue = text(
                "NETWORK --", 21, NEON, true);

        networkCard.addView(networkValue);

        addSpace(networkCard, 5);

        networkCard.addView(text(
                "Use BOOST PING to test internet response.",
                11, MUTED, false));

        addSpace(root, 12);
        root.addView(networkCard);

        addSpace(root, 24);

        addSection(root,
                "ZAAX CONTROL CENTER",
                "Gaming tools and device settings");

        addSpace(root, 13);

        for (int i = 0; i < featureNames.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(
                    LinearLayout.HORIZONTAL);

            Button first = featureButton(
                    featureIcons[i], featureNames[i]);

            row.addView(first,
                    new LinearLayout.LayoutParams(
                            0, dp(64), 1));

            View spacer = new View(this);

            row.addView(spacer,
                    new LinearLayout.LayoutParams(
                            dp(10), 1));

            if (i + 1 < featureNames.length) {
                Button second = featureButton(
                        featureIcons[i + 1],
                        featureNames[i + 1]);

                row.addView(second,
                        new LinearLayout.LayoutParams(
                                0, dp(64), 1));
            }

            root.addView(row);
            addSpace(root, 10);
        }

        addSpace(root, 15);

        TextView footer = text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                11, MUTED, true);

        footer.setGravity(Gravity.CENTER);
        root.addView(footer);
    }

    // =================================================
    // GAME LIBRARY
    // =================================================

    private void loadGameLibrary() {
        gamePackages.clear();
        gameNames.clear();

        Set<String> saved = getSharedPreferences(
                PREFS, MODE_PRIVATE
        ).getStringSet(KEY_GAMES, new HashSet<>());

        if (saved == null) return;

        for (String packageName : new HashSet<>(saved)) {
            String name = getAppName(packageName);

            if (name != null) {
                gamePackages.add(packageName);
                gameNames.add(name);
            }
        }
    }

    private void saveGameLibrary() {
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putStringSet(
                        KEY_GAMES,
                        new HashSet<>(gamePackages))
                .apply();
    }

    private String getAppName(String packageName) {
        try {
            ApplicationInfo info =
                    getPackageManager().getApplicationInfo(
                            packageName, 0);

            return getPackageManager()
                    .getApplicationLabel(info).toString();

        } catch (Exception e) {
            return null;
        }
    }

    private void discoverInstalledGames() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> apps =
                getPackageManager().queryIntentActivities(
                        intent, 0);

        for (ResolveInfo resolve : apps) {
            if (resolve.activityInfo == null) continue;

            ApplicationInfo info =
                    resolve.activityInfo.applicationInfo;

            if (info == null) continue;

            boolean isGame = (info.flags
                    & ApplicationInfo.FLAG_IS_GAME) != 0;

            if (!isGame) continue;

            String packageName = info.packageName;

            if (!gamePackages.contains(packageName)) {
                String name = getAppName(packageName);

                if (name != null) {
                    gamePackages.add(packageName);
                    gameNames.add(name);
                }
            }
        }

        saveGameLibrary();
    }

    private void refreshGameLibrary() {
        discoverInstalledGames();
        renderGameLibrary();

        Toast.makeText(
                this,
                "GAME LIBRARY UPDATED",
                Toast.LENGTH_SHORT).show();
    }

    private void addGameDialog() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> apps =
                getPackageManager().queryIntentActivities(
                        intent, 0);

        ArrayList<AppEntry> entries =
                new ArrayList<>();

        for (ResolveInfo resolve : apps) {
            if (resolve.activityInfo == null) continue;

            ApplicationInfo info =
                    resolve.activityInfo.applicationInfo;

            if (info == null) continue;

            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }

            String packageName = info.packageName;

            if (gamePackages.contains(packageName)) continue;

            String name = getAppName(packageName);

            if (name == null) continue;

            boolean exists = false;

            for (AppEntry entry : entries) {
                if (entry.packageName.equals(packageName)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                entries.add(new AppEntry(name, packageName));
            }
        }

        if (entries.isEmpty()) {
            show("ADD GAME",
                    "Tidak ada aplikasi baru yang tersedia.");
            return;
        }

        Collections.sort(entries,
                new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return a.name.compareToIgnoreCase(b.name);
                    }
                });

        String[] choices = new String[entries.size()];

        for (int i = 0; i < entries.size(); i++) {
            choices[i] = entries.get(i).name;
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.select_dialog_item,
                        choices) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView item = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent);

                        item.setTextColor(WHITE);
                        item.setTextSize(15);
                        item.setPadding(
                                dp(20), dp(13),
                                dp(20), dp(13));

                        return item;
                    }
                };

        AlertDialog dialog = zaaxDialog("SELECT APP")
                .setAdapter(adapter, (d, which) -> {
                    AppEntry entry = entries.get(which);

                    if (!gamePackages.contains(entry.packageName)) {
                        gamePackages.add(entry.packageName);
                        gameNames.add(entry.name);

                        saveGameLibrary();
                        renderGameLibrary();

                        Toast.makeText(
                                this,
                                entry.name + " ADDED",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    private void removeGame(int position) {
        if (position < 0 ||
                position >= gamePackages.size()) return;

        String name = gameNames.get(position);

        gamePackages.remove(position);
        gameNames.remove(position);

        saveGameLibrary();
        renderGameLibrary();

        Toast.makeText(
                this,
                name + " REMOVED",
                Toast.LENGTH_SHORT).show();
    }

    private void launchGame(int position) {
        if (position < 0 ||
                position >= gamePackages.size()) return;

        String packageName = gamePackages.get(position);
        String name = gameNames.get(position);

        try {
            Intent launch = getPackageManager()
                    .getLaunchIntentForPackage(packageName);

            if (launch == null) {
                show("GAME UNAVAILABLE",
                        name + " tidak dapat dibuka.");
                return;
            }

            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);

        } catch (Exception e) {
            show("LAUNCH ERROR",
                    "Tidak dapat membuka " + name);
        }
    }

    private void renderGameLibrary() {
        if (gameListContainer == null) return;

        gameListContainer.removeAllViews();

        if (gamePackages.isEmpty()) {
            TextView empty = text(
                    "Belum ada game di koleksi.\n"
                            + "Tekan ADD GAME untuk memilih aplikasi.",
                    12, MUTED, false);

            empty.setGravity(Gravity.CENTER);
            empty.setPadding(
                    dp(12), dp(24), dp(12), dp(24));

            gameListContainer.addView(empty);
            return;
        }

        for (int i = 0; i < gamePackages.size(); i++) {
            final int position = i;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(
                    LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(
                    dp(12), dp(10), dp(10), dp(10));
            item.setBackground(round(PANEL2, 15));

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(
                    LinearLayout.VERTICAL);

            details.addView(text(
                    gameNames.get(i), 14, WHITE, true));

            details.addView(text(
                    gamePackages.get(i), 9, MUTED, false));

            item.addView(details,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button play = smallButton("PLAY");
            play.setOnClickListener(v ->
                    launchGame(position));

            Button remove = smallButton("×");
            remove.setTextSize(18);
            remove.setOnClickListener(v ->
                    confirmRemove(position));

            item.addView(play);
            addHorizontalSpace(item, 6);
            item.addView(remove);

            gameListContainer.addView(item);
            addSpace(gameListContainer, 8);
        }
    }

    private void confirmRemove(int position) {
        if (position < 0 ||
                position >= gameNames.size()) return;

        String name = gameNames.get(position);

        AlertDialog dialog = zaaxDialog("REMOVE GAME")
                .setMessage(
                        "Hapus " + name
                                + " dari ZAAX Game Library?\n"
                                + "Aplikasi tidak akan di-uninstall.")
                .setPositiveButton("REMOVE",
                        (d, w) -> removeGame(position))
                .setNegativeButton("CANCEL", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // =================================================
    // DIALOGS
    // =================================================

    private AlertDialog.Builder zaaxDialog(String title) {
        return new AlertDialog.Builder(
                this,
                android.R.style.Theme_Material_Dialog_Alert
        ).setTitle(title);
    }

    private void styleDialog(AlertDialog dialog) {
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        round(PANEL2, 22));
            }

            int titleId = getResources().getIdentifier(
                    "alertTitle", "id", "android");

            TextView titleView =
                    dialog.findViewById(titleId);

            TextView messageView =
                    dialog.findViewById(android.R.id.message);

            if (titleView != null) {
                titleView.setTextColor(NEON);
                titleView.setTypeface(
                        Typeface.DEFAULT, Typeface.BOLD);
            }

            if (messageView != null) {
                messageView.setTextColor(WHITE);
                messageView.setTextSize(15);
            }

            Button positive = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE);

            Button negative = dialog.getButton(
                    AlertDialog.BUTTON_NEGATIVE);

            Button neutral = dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL);

            if (positive != null) positive.setTextColor(NEON);
            if (negative != null) negative.setTextColor(NEON);
            if (neutral != null) neutral.setTextColor(NEON);

            if (dialog.getListView() != null) {
                dialog.getListView().setBackgroundColor(PANEL2);
                dialog.getListView().setDivider(
                        new android.graphics.drawable.ColorDrawable(
                                Color.rgb(25, 65, 82)));
                dialog.getListView().setDividerHeight(dp(1));
            }
        });
    }

    private void show(String title, String message) {
        AlertDialog dialog = zaaxDialog(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // =================================================
    // LIVE MONITORING
    // =================================================

    private void updateDashboard() {
        try {
            updateCpu();
            updateRam();
            updateStorage();
            updateNetwork();
        } catch (Exception ignored) {
        }
    }

    private void updateCpu() {
        if (cpuValue == null || cpuDetail == null) return;

        try {
            long current = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq");

            long maximum = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq");

            if (current > 0) {
                cpuValue.setText(String.format(
                        Locale.US, "%.2f GHz",
                        current / 1000000.0));

                if (maximum > 0) {
                    cpuDetail.setText(String.format(
                            Locale.US,
                            "Maximum reported: %.2f GHz",
                            maximum / 1000000.0));
                } else {
                    cpuDetail.setText(
                            "Current frequency • CPU 0");
                }
            } else {
                cpuValue.setText("N/A");
                cpuDetail.setText(
                        "Frequency unavailable on this device");
            }
        } catch (Exception e) {
            cpuValue.setText("N/A");
            cpuDetail.setText("CPU frequency unavailable");
        }
    }

    private long readCpuFrequency(String path) {
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(path))) {

            String value = reader.readLine();

            if (value != null) {
                return Long.parseLong(value.trim());
            }
        } catch (Exception ignored) {
        }

        return 0;
    }

    private void updateRam() {
        if (ramValue == null || ramDetail == null ||
                ramBar == null) return;

        ActivityManager manager =
                (ActivityManager) getSystemService(
                        ACTIVITY_SERVICE);

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        long total = memory.totalMem;
        long available = memory.availMem;
        long used = Math.max(0, total - available);

        int percent = total > 0
                ? (int) (used * 100 / total) : 0;

        ramValue.setText(percent + "%");

        ramDetail.setText(
                formatGB(used) + " used  /  "
                        + formatGB(total) + " total");

        ramBar.setProgress(percent);
    }

    private void updateStorage() {
        if (storageValue == null || storageDetail == null ||
                storageBar == null) return;

        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();
            long used = Math.max(0, total - free);

            int percent = total > 0
                    ? (int) (used * 100 / total) : 0;

            storageValue.setText(percent + "%");

            storageDetail.setText(
                    formatGB(used) + " used  /  "
                            + formatGB(total) + " total");

            storageBar.setProgress(percent);

        } catch (Exception e) {
            storageValue.setText("N/A");
            storageDetail.setText(
                    "Storage information unavailable");
        }
    }

    private void updateNetwork() {
        if (networkValue == null || networkStatus == null) return;

        try {
            ConnectivityManager manager =
                    (ConnectivityManager) getSystemService(
                            CONNECTIVITY_SERVICE);

            Network network = manager.getActiveNetwork();

            NetworkCapabilities capabilities =
                    manager.getNetworkCapabilities(network);

            boolean connected = capabilities != null
                    && capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);

            if (connected) {
                networkStatus.setText("CONNECTED");
                networkValue.setText("NETWORK ONLINE");
            } else {
                networkStatus.setText("OFFLINE");
                networkValue.setText("NO CONNECTION");
            }

        } catch (Exception e) {
            networkStatus.setText("UNKNOWN");
            networkValue.setText("NETWORK UNAVAILABLE");
        }
    }

    // =================================================
    // UI COMPONENTS
    // =================================================

    private Button featureButton(String icon, String name) {
        Button button = new Button(this);

        button.setText(icon + "  " + name);
        button.setTextColor(WHITE);
        button.setTextSize(11);
        button.setTypeface(
                Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setBackground(round(PANEL2, 16));

        button.setOnClickListener(v ->
                runFeature(name));

        return button;
    }

    private Button smallButton(String label) {
        Button button = new Button(this);

        button.setText(label);
        button.setTextColor(NEON);
        button.setTextSize(10);
        button.setTypeface(
                Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setMinWidth(dp(44));
        button.setPadding(
                dp(8), 0, dp(8), 0);
        button.setBackground(round(BG, 12));

        return button;
    }

    private void addSection(
            LinearLayout parent,
            String title,
            String subtitle) {

        parent.addView(text(
                "▌ " + title, 16, NEON, true));

        addSpace(parent, 4);

        parent.addView(text(
                subtitle, 11, MUTED, false));
    }

    private LinearLayout card(int color) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(round(color, 22));
        return layout;
    }

    private TextView text(
            String value, int size, int color, boolean bold) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        view.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL);

        return view;
    }

    private ProgressBar progressBar() {
        ProgressBar bar = new ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal);

        bar.setMax(100);
        bar.setProgress(0);

        bar.setProgressTintList(
                ColorStateList.valueOf(NEON));

        bar.setProgressBackgroundTintList(
                ColorStateList.valueOf(
                        Color.rgb(24, 55, 69)));

        return bar;
    }

    private GradientDrawable round(
            int color, int radius) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(
                dp(1), Color.rgb(0, 95, 120));

        return drawable;
    }

    private void addSpace(
            LinearLayout parent, int height) {

        View space = new View(this);

        parent.addView(space,
                new LinearLayout.LayoutParams(
                        1, dp(height)));
    }

    private void addHorizontalSpace(
            LinearLayout parent, int width) {

        View space = new View(this);

        parent.addView(space,
                new LinearLayout.LayoutParams(
                        dp(width), 1));
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private String formatGB(long bytes) {
        return String.format(
                Locale.US, "%.2f GB",
                bytes / 1073741824.0);
    }

    // =================================================
    // FEATURES
    // =================================================

    private void runFeature(String name) {
        switch (name) {
            case "ANTI LAG":
                antiLag();
                break;

            case "BOOST GAME":
                showGameChoices();
                break;

            case "BOOST PING":
                testPing();
                break;

            case "GAMING MONITOR":
                startGamingMonitor();
                break;

            case "FAST TOUCH":
                openSettings(Settings.ACTION_SETTINGS);
                break;

            case "REFRESH RATE":
                refreshInfo();
                break;

            case "DEVICE INFO":
                deviceInfo();
                break;

            case "CPU INFO":
                cpuInfo();
                break;

            case "RESOLUTION":
                resolutionInfo();
                break;

            case "STORAGE INFO":
                storageInfo();
                break;
        }
    }

    private void showGameChoices() {
        if (gameNames.isEmpty()) {
            show("ZAAX GAME BOOSTER",
                    "Belum ada game di Game Library.\n"
                            + "Tambahkan game terlebih dahulu.");
            return;
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.select_dialog_item,
                        gameNames.toArray(new String[0])) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView item = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent);

                        item.setTextColor(WHITE);
                        item.setTextSize(15);
                        item.setPadding(
                                dp(22), dp(14),
                                dp(22), dp(14));

                        return item;
                    }
                };

        AlertDialog dialog = zaaxDialog("ZAAX GAME BOOSTER")
                .setAdapter(adapter, (d, which) ->
                        launchGame(which))
                .setNegativeButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    private void antiLag() {
        try {
            ActivityManager manager =
                    (ActivityManager) getSystemService(
                            ACTIVITY_SERVICE);

            ActivityManager.MemoryInfo memory =
                    new ActivityManager.MemoryInfo();

            manager.getMemoryInfo(memory);

            long total = memory.totalMem / 1048576;
            long available = memory.availMem / 1048576;
            long used = Math.max(0, total - available);

            int percent = total > 0
                    ? (int) (available * 100 / total) : 0;

            String status = memory.lowMemory || percent < 15
                    ? "LOW MEMORY WARNING"
                    : percent < 30
                    ? "MEMORY MODERATE"
                    : "MEMORY AVAILABLE";

            show("ZAAX ANTI LAG",
                    "TOTAL RAM: " + total + " MB\n"
                            + "USED RAM: " + used + " MB\n"
                            + "AVAILABLE RAM: " + available + " MB\n"
                            + "AVAILABLE: " + percent + "%\n\n"
                            + "STATUS: " + status
                            + "\n\nTutup aplikasi yang tidak digunakan "
                            + "melalui pengaturan Android bila diperlukan.");

        } catch (Exception e) {
            show("ANTI LAG",
                    "Memory information unavailable.");
        }
    }

    private void testPing() {
        AlertDialog dialog = zaaxDialog("BOOST PING")
                .setMessage("Testing internet response...")
                .setPositiveButton("OK", null)
                .create();

        styleDialog(dialog);
        dialog.show();

        new Thread(() -> {
            long start = System.currentTimeMillis();
            String result;
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://www.google.com/generate_204");

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int response = connection.getResponseCode();

                result = "INTERNET RESPONSE: "
                        + (System.currentTimeMillis() - start)
                        + " ms\nHTTP STATUS: " + response
                        + "\n\nIni bukan ping server game.";

            } catch (Exception e) {
                result = "Tes koneksi gagal atau timeout.";
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            String output = result;

            runOnUiThread(() ->
                    show("BOOST PING", output));

        }).start();
    }

    private void startGamingMonitor() {
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(this)) {

            AlertDialog dialog =
                    zaaxDialog("MONITOR PERMISSION")
                            .setMessage(
                                    "Izinkan ZAAX menampilkan panel monitor.")
                            .setPositiveButton("ALLOW", (d, w) -> {
                                Intent intent = new Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + getPackageName()));

                                startActivity(intent);
                            })
                            .setNegativeButton("CANCEL", null)
                            .create();

            styleDialog(dialog);
            dialog.show();
            return;
        }

        try {
            Intent service =
                    new Intent(this, MonitorService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(service);
            } else {
                startService(service);
            }

            Toast.makeText(
                    this,
                    "MONITOR STARTING",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            show("MONITOR",
                    "Tidak dapat memulai monitor.");
        }
    }

    private void refreshInfo() {
        StringBuilder info = new StringBuilder();

        try {
            android.view.Display display =
                    getWindowManager().getDefaultDisplay();

            info.append("CURRENT REFRESH RATE: ")
                    .append(String.format(
                            Locale.US, "%.1f Hz",
                            display.getRefreshRate()));

            if (Build.VERSION.SDK_INT >= 23) {
                info.append("\n\nSUPPORTED MODES:");

                for (android.view.Display.Mode mode :
                        display.getSupportedModes()) {

                    info.append("\n")
                            .append(mode.getPhysicalWidth())
                            .append(" x ")
                            .append(mode.getPhysicalHeight())
                            .append(" - ")
                            .append(mode.getRefreshRate())
                            .append(" Hz");
                }
            }

        } catch (Exception e) {
            info.append("Information unavailable.");
        }

        show("REFRESH RATE", info.toString());
    }

    private void deviceInfo() {
        ActivityManager manager =
                (ActivityManager) getSystemService(
                        ACTIVITY_SERVICE);

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        show("DEVICE INFORMATION",
                "MODEL: " + Build.MODEL
                        + "\nBRAND: " + Build.BRAND
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nANDROID: " + Build.VERSION.RELEASE
                        + "\nSDK: " + Build.VERSION.SDK_INT
                        + "\nTOTAL RAM: "
                        + memory.totalMem / 1048576 + " MB"
                        + "\nAVAILABLE RAM: "
                        + memory.availMem / 1048576 + " MB");
    }

    private void cpuInfo() {
        show("CPU INFORMATION",
                "PROCESSOR: " + Build.HARDWARE
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nCPU CORES: "
                        + Runtime.getRuntime()
                        .availableProcessors()
                        + "\nARCHITECTURE: "
                        + Build.SUPPORTED_ABIS[0]
                        + "\n\nCPU CLOCK CONTROL IS RESTRICTED BY ANDROID.");
    }

    private void resolutionInfo() {
        int width =
                getResources().getDisplayMetrics().widthPixels;

        int height =
                getResources().getDisplayMetrics().heightPixels;

        float density =
                getResources().getDisplayMetrics().density;

        show("RESOLUTION INFORMATION",
                "SCREEN WIDTH: " + width + " px"
                        + "\nSCREEN HEIGHT: " + height + " px"
                        + "\nDENSITY: "
                        + String.format(
                                Locale.US, "%.2f", density));
    }

    private void storageInfo() {
        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();

            show("STORAGE INFORMATION",
                    "TOTAL STORAGE: " + formatGB(total)
                            + "\nUSED STORAGE: "
                            + formatGB(total - free)
                            + "\nAVAILABLE STORAGE: "
                            + formatGB(free));

        } catch (Exception e) {
            show("STORAGE",
                    "Information unavailable.");
        }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Settings unavailable",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // =================================================
    // ACTIVITY LIFECYCLE
    // =================================================

    @Override
    protected void onResume() {
        super.onResume();

        handler.removeCallbacks(updateTask);
        handler.post(updateTask);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(updateTask);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
